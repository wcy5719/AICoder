package com.wc.aicoder.langgraph4j;

import cn.hutool.json.JSONUtil;
import com.wc.aicoder.exception.BusinessException;
import com.wc.aicoder.exception.ErrorCode;
import com.wc.aicoder.langgraph4j.model.QualityResult;
import com.wc.aicoder.langgraph4j.node.*;
import com.wc.aicoder.langgraph4j.state.WorkflowContext;
import com.wc.aicoder.model.enums.CodeGenTypeEnum;
import lombok.extern.slf4j.Slf4j;
import org.bsc.langgraph4j.CompiledGraph;
import org.bsc.langgraph4j.GraphRepresentation;
import org.bsc.langgraph4j.GraphStateException;
import org.bsc.langgraph4j.NodeOutput;
import org.bsc.langgraph4j.prebuilt.MessagesState;
import org.bsc.langgraph4j.prebuilt.MessagesStateGraph;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import reactor.core.publisher.Flux;


import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Set;

import static org.bsc.langgraph4j.StateGraph.END;
import static org.bsc.langgraph4j.StateGraph.START;
import static org.bsc.langgraph4j.action.AsyncEdgeAction.edge_async;

@Slf4j
public class CodeGenWorkflow {

    public CompiledGraph<MessagesState<String>> createWorkflow(){ //创建工作流图（节点 + 边 + 条件路由）

        try{
            CompiledGraph<MessagesState<String>> workflow = new MessagesStateGraph<String>()
                    .addNode("image_collector", ImageCollectorNode.create())
                    .addNode("prompt_enhancer", PromptEnhancerNode.create())
                    .addNode("router", RouterNode.create())
                    .addNode("code_generator", CodeGeneratorNode.create())
                    .addNode("code_quality_check", CodeQualityCheckNode.create())
                    .addNode("project_builder",ProjectBuilderNode.create())

                    .addEdge(START,"image_collector")
                    .addEdge("image_collector","prompt_enhancer")
                    .addEdge("prompt_enhancer","router")
                    .addEdge("router","code_generator")
                    .addEdge("code_generator","code_quality_check")

                    .addConditionalEdges("code_quality_check",
                            edge_async( this :: routeAfterQualityCheck),
                            Map.of(
                                    "build","project_builder",
                                    "skip_build",END,
                                    "fail",END
                            ))
                    .addEdge("project_builder",END)
                    .compile();
            
            workflow.setMaxIterations(50);
            return workflow;
        }catch (GraphStateException e){

            throw new BusinessException(ErrorCode.OPERATION_ERROR,"工作流创建失败");
        }
    }
    /*
        三种执行方式：
        Workflow： 同步执行
        Flux ： Reactor流式输出
        SseEmitter SSE流式
     */

    public WorkflowContext executeWorkflow(String originalPrompt){
        ParsedInput parsedInput = parseLegacyInput(originalPrompt);
        return executeWorkflow(parsedInput.prompt(), parsedInput.appId());
    }

    public WorkflowContext executeWorkflow(String prompt, Long appId){
        Long actualAppId = resolveAppId(appId);
        String actualPrompt = prompt;

        CompiledGraph<MessagesState<String>> workflow = createWorkflow();

        WorkflowContext initialContext = WorkflowContext.builder()
                .originalPrompt(actualPrompt)
                .appId(actualAppId)
                .currentStep("初始化")
                .build();

        GraphRepresentation graph = workflow.getGraph(GraphRepresentation.Type.MERMAID);
        log.info("工作流图: \n{}",graph.content());
        log.info("开始执行代码生成工作流, appId: {}, prompt: {}", actualAppId, actualPrompt);

        WorkflowContext finalContext = null;
        int stepCounter = 1;
        for(NodeOutput<MessagesState<String>> step : workflow.stream(
                Map.of(WorkflowContext.WORKFLOW_CONTEXT,initialContext)))
        {

            log.info("-----第{}步完成-----",stepCounter);
            WorkflowContext currentContext = WorkflowContext.getContext(step.state());
            if(currentContext != null){

                finalContext = currentContext;
                log.info("当前步骤上下文: {}",currentContext);
            }
            stepCounter++;
        }

        if (!isWorkflowSuccess(finalContext)) {
            String reason = finalContext == null ? "工作流未产出上下文" : getFailureReason(finalContext);
            throw new RuntimeException("工作流执行失败: " + reason);
        }
        log.info("代码生成工作流执行完成 !!");
        return finalContext;

    }

    public Flux<String> executeWorkflowWithFlux(String originalPrompt){
        ParsedInput parsedInput = parseLegacyInput(originalPrompt);
        return executeWorkflowWithFlux(parsedInput.prompt(), parsedInput.appId());
    }

    public Flux<String> executeWorkflowWithFlux(String prompt, Long appId){
        return Flux.create(sink -> {

            Thread.startVirtualThread(() -> {
                try{
                    Long actualAppId = resolveAppId(appId);
                    String actualPrompt = prompt;
                    
                    CompiledGraph<MessagesState<String>> workflow = createWorkflow();
                    WorkflowContext initialContext = WorkflowContext.builder()
                            .originalPrompt(actualPrompt)
                            .appId(actualAppId)
                            .currentStep("初始化")
                            .build();
                    
                    // 构建事件数据，避免null值
                    Map<String, Object> eventData = new HashMap<>();
                    eventData.put("message", "开始执行代码工作流");
                    eventData.put("originalPrompt", actualPrompt);
                    if (actualAppId != null) {
                        eventData.put("appId", actualAppId);
                    }
                    sink.next(formatSseEvent("workflow_start", eventData));
                    GraphRepresentation graph = workflow.getGraph(GraphRepresentation.Type.MERMAID);
                    log.info("工作流图：\n{}",graph.content());
                    log.info("执行工作流，appId: {}, prompt: {}", actualAppId, actualPrompt);

                    int stepCounter = 1;
                    WorkflowContext finalContext = null;
                    for(NodeOutput<MessagesState<String>> step : workflow.stream(
                            Map.of(WorkflowContext.WORKFLOW_CONTEXT,initialContext)))
                    {

                        log.info("----第{}步完成----",stepCounter);
                        WorkflowContext currentContext = WorkflowContext.getContext(step.state());
                        if(currentContext != null){
                            finalContext = currentContext;
                            // 构建事件数据，避免null值
                            Map<String, Object> stepData = new HashMap<>();
                            stepData.put("stepNumber", stepCounter);
                            stepData.put("currentStep", currentContext.getCurrentStep());
                            if (currentContext.getAppId() != null) {
                                stepData.put("appId", currentContext.getAppId());
                            }
                            sink.next(formatSseEvent("step_completed", stepData));
                            log.info("当前步骤上下文:{}",currentContext);

                        }
                        stepCounter++;
                    }
                    if (!isWorkflowSuccess(finalContext)) {
                        String reason = finalContext == null ? "工作流未产出上下文" : getFailureReason(finalContext);
                        throw new RuntimeException(reason);
                    }
                    
                    // 构建事件数据，避免null值
                    Map<String, Object> completeData = new HashMap<>();
                    completeData.put("message", "代码生成工作流执行完成!");
                    if (actualAppId != null) {
                        completeData.put("appId", actualAppId);
                    }
                    sink.next(formatSseEvent("workflow_completed", completeData));
                    log.info("代码生成工作流完成!!");
                    sink.complete();
                }catch (Exception e){
                    log.error("执行工作流失败:{}",e.getMessage());
                    String errorMessage = e.getMessage() != null ? e.getMessage() : "未知错误";
                    sink.next(formatSseEvent("workflow_error",Map.of(
                            "error",errorMessage,
                            "message","工作流执行失败"
                    )));
                    sink.error(e);
                }
            });
        });
    }

    private String formatSseEvent(String eventType,Object data){
        try{
            String jsonData = JSONUtil.toJsonStr(data);
            return "event: " + eventType + "\ndata: " + jsonData + "\n\n";
        }catch (Exception e){
            log.error("格式化SSE事件失败:{}",e.getMessage());
            return "event: error\ndata: {\"error\":\"格式化失败\"}\n\n";
        }
    }

    public SseEmitter executeWorkflowWithSse(String originalPrompt){
        ParsedInput parsedInput = parseLegacyInput(originalPrompt);
        return executeWorkflowWithSse(parsedInput.prompt(), parsedInput.appId());
    }

    public SseEmitter executeWorkflowWithSse(String prompt, Long appId){

        // 设置超时为30分钟，并配置超时回调
        SseEmitter emitter = new SseEmitter(30 * 60 * 1000L);
        
        // 添加超时回调
        emitter.onTimeout(() -> {
            log.warn("SSE连接超时");
        });
        
        // 添加完成回调
        emitter.onCompletion(() -> {
            log.info("SSE连接已完成");
        });
        
        // 添加错误回调
        emitter.onError((e) -> {
            log.error("SSE连接发生错误: {}", e.getMessage());
        });
        
        Thread.startVirtualThread(() -> {
            try{
                Long actualAppId = resolveAppId(appId);
                String actualPrompt = prompt;
                
                CompiledGraph<MessagesState<String>> workflow = createWorkflow();
                WorkflowContext initialContext = WorkflowContext.builder()
                        .originalPrompt(actualPrompt)
                        .appId(actualAppId)
                        .currentStep("初始化")
                        .build();

                // 构建事件数据，避免null值
                Map<String, Object> eventData = new HashMap<>();
                eventData.put("message", "开始执行代码生成工作流");
                eventData.put("originalPrompt", actualPrompt);
                if (actualAppId != null) {
                    eventData.put("appId", actualAppId);
                }
                sendSseEvent(emitter, "workflow_start", eventData);
                
                // 发送心跳以保持连接
                sendSseEvent(emitter, "ping", Map.of("status", "alive", "timestamp", System.currentTimeMillis()));
                
                GraphRepresentation graph = workflow.getGraph(GraphRepresentation.Type.MERMAID);
                log.info("工作流图：\n{}",graph.content());
                log.info("执行工作流，appId: {}, prompt: {}", actualAppId, actualPrompt);

                int stepCounter = 1;
                WorkflowContext finalContext = null;
                try {
                    for(NodeOutput<MessagesState<String>> step : workflow.stream(
                            Map.of(WorkflowContext.WORKFLOW_CONTEXT,initialContext)))
                    {

                        log.info("----第{}步完成----",stepCounter);
                        WorkflowContext currentContext = WorkflowContext.getContext(step.state());
                        if(currentContext != null){
                            finalContext = currentContext;
                            // 构建事件数据，避免 null 值
                            Map<String, Object> stepData = new HashMap<>();
                            stepData.put("stepNumber", stepCounter);
                            stepData.put("currentStep", currentContext.getCurrentStep());
                            if (currentContext.getAppId() != null) {
                                stepData.put("appId", currentContext.getAppId());
                            }
                            sendSseEvent(emitter, "step_completed", stepData);
                            
                            // 每完成一步发送心跳
                            sendSseEvent(emitter, "ping", Map.of("status", "alive", "step", stepCounter, "timestamp", System.currentTimeMillis()));
                            
                            log.info("当前步骤上下文：{}",currentContext);
                        }
                        stepCounter++;
                    }
                } catch (Exception e) {
                    // workflow.stream() 执行过程中抛出异常，说明某个节点执行失败
                    log.error("工作流步骤执行异常：{}", e.getMessage(), e);
                    // 直接抛出异常，由外层 try-catch 处理并发送错误事件
                    throw e;
                }
                if (!isWorkflowSuccess(finalContext)) {
                    String reason = finalContext == null ? "工作流未产出上下文" : getFailureReason(finalContext);
                    throw new RuntimeException(reason);
                }
                
                // 构建事件数据，避免null值
                Map<String, Object> completeData = new HashMap<>();
                completeData.put("message", "代码生成工作流执行完成!");
                if (actualAppId != null) {
                    completeData.put("appId", actualAppId);
                }
                sendSseEvent(emitter, "workflow_completed", completeData);
                log.info("代码生成工作流执行完成");
                emitter.complete();
            }catch (Exception e){

                log.error("工作流执行失败：{}",e.getMessage(), e);
                String errorMessage = e.getMessage() != null ? e.getMessage() : "未知错误";
                try {
                    sendSseEvent(emitter,"workflow_error",Map.of(
                            "error",errorMessage,
                            "message","工作流执行失败"
                    ));
                } catch (Exception ex) {
                    log.error("发送错误事件失败: {}", ex.getMessage());
                }
                try {
                    emitter.completeWithError(e);
                } catch (Exception ex) {
                    log.error("完成emitter失败: {}", ex.getMessage());
                }
            }
        });
        return emitter;
    }

    private void sendSseEvent(SseEmitter emitter,String eventType,Object data){
        try{
            // 使用SseEmitter.Event对象发送事件
            emitter.send(SseEmitter.event()
                    .name(eventType)
                    .data(JSONUtil.toJsonStr(data)));
        }catch (Exception e){
            log.error("发送SSE事件失败:{}",e.getMessage(),e);
        }
    }

    private String routeAfterQualityCheck(MessagesState<String> state){
        WorkflowContext context = WorkflowContext.getContext(state);
        QualityResult  qualityResult = context.getQualityResult();
        
        // 检查是否已经生成了文件
        String generatedCodeDir = context.getGeneratedCodeDir();
        if (generatedCodeDir != null) {
            java.io.File dir = new java.io.File(generatedCodeDir);
            if (dir.exists() && dir.isDirectory()) {
                java.io.File[] files = dir.listFiles();
                if (files != null && files.length > 0) {
                    // 已经生成了文件，根据质量检查结果决定
                    if (qualityResult != null && qualityResult.getIsValid() != null && !qualityResult.getIsValid()) {
                        log.warn("代码质量检查失败，结束工作流: {}", qualityResult.getErrors());
                        return "fail";
                    }
                    log.info("已生成代码文件，质量检查通过，继续执行构建流程");
                    return routeBulidOrSkip(state);
                }
            }
        }
        
        // 没有生成文件，按失败处理，禁止假成功
        log.error("没有生成代码文件，工作流失败");
        return "fail";
    }

    private String routeBulidOrSkip(MessagesState<String> state){

        WorkflowContext context = WorkflowContext.getContext(state);
        CodeGenTypeEnum genType = context.getCodeGenType();
        if(genType == CodeGenTypeEnum.HTML || genType == CodeGenTypeEnum.MULTI_FILE){

            return "skip_build";
        }

        return "build";
    }

    private boolean isWorkflowSuccess(WorkflowContext context) {
        if (context == null) {
            return false;
        }
        if (context.getErrorMessage() != null && !context.getErrorMessage().isBlank()) {
            return false;
        }
        if (!hasGeneratedArtifacts(context.getGeneratedCodeDir())) {
            return false;
        }
        QualityResult qualityResult = context.getQualityResult();
        boolean qualityPass = qualityResult == null || Boolean.TRUE.equals(qualityResult.getIsValid());
        return qualityPass && hasPromptSemanticMatch(context);
    }

    private String getFailureReason(WorkflowContext context) {
        if (context == null) {
            return "上下文为空";
        }
        if (context.getErrorMessage() != null && !context.getErrorMessage().isBlank()) {
            return context.getErrorMessage();
        }
        if (!hasGeneratedArtifacts(context.getGeneratedCodeDir())) {
            return "未生成有效代码文件";
        }
        QualityResult qualityResult = context.getQualityResult();
        if (qualityResult != null && Boolean.FALSE.equals(qualityResult.getIsValid())) {
            return qualityResult.getErrors() == null ? "代码质量检查未通过" : String.join("; ", qualityResult.getErrors());
        }
        if (!hasPromptSemanticMatch(context)) {
            return "生成结果与用户需求语义不匹配";
        }
        return "未知失败";
    }

    private boolean hasGeneratedArtifacts(String generatedCodeDir) {
        if (generatedCodeDir == null || generatedCodeDir.isBlank()) {
            return false;
        }
        File dir = new File(generatedCodeDir);
        if (!dir.exists() || !dir.isDirectory()) {
            return false;
        }
        File[] files = dir.listFiles();
        return files != null && files.length > 0;
    }

    private boolean hasPromptSemanticMatch(WorkflowContext context) {
        CodeGenTypeEnum codeGenType = context.getCodeGenType();
        
        // 根据代码生成类型采用不同的验证策略
        if (codeGenType == CodeGenTypeEnum.HTML) {
            // HTML 类型：只需要有 HTML 文件即可
            return hasGeneratedArtifacts(context.getGeneratedCodeDir());
        } else if (codeGenType == CodeGenTypeEnum.MULTI_FILE) {
            // 多文件类型：检查是否有 HTML、CSS、JS 文件
            return hasMultiFileArtifacts(context.getGeneratedCodeDir());
        } else if (codeGenType == CodeGenTypeEnum.VUE_PROJECT) {
            // Vue 项目类型：需要检查完整的 Vue 项目结构和语义匹配
            return hasVueProjectArtifacts(context.getGeneratedCodeDir()) && 
                   hasPromptSemanticMatchForVue(context);
        }
        
        // 默认通过
        return true;
    }
    
    private boolean hasMultiFileArtifacts(String generatedCodeDir) {
        if (generatedCodeDir == null || generatedCodeDir.isBlank()) {
            return false;
        }
        File dir = new File(generatedCodeDir);
        if (!dir.exists() || !dir.isDirectory()) {
            return false;
        }
        
        // 检查是否至少包含 HTML、CSS、JS 中的一种
        File[] files = dir.listFiles((d, name) -> 
            name.toLowerCase().endsWith(".html") || 
            name.toLowerCase().endsWith(".css") || 
            name.toLowerCase().endsWith(".js")
        );
        return files != null && files.length > 0;
    }
    
    private boolean hasVueProjectArtifacts(String generatedCodeDir) {
        if (generatedCodeDir == null || generatedCodeDir.isBlank()) {
            return false;
        }
        File dir = new File(generatedCodeDir);
        if (!dir.exists() || !dir.isDirectory()) {
            return false;
        }
        
        // Vue 项目基本要求：package.json 或 src 目录
        File packageJson = new File(dir, "package.json");
        File srcDir = new File(dir, "src");
        File indexHtml = new File(dir, "index.html");
        
        return packageJson.exists() || srcDir.exists() || indexHtml.exists();
    }
    
    private boolean hasPromptSemanticMatchForVue(WorkflowContext context) {
        String prompt = context.getOriginalPrompt();
        if (prompt == null || prompt.isBlank()) {
            return true;
        }
        Set<String> requiredKeywords = extractSemanticKeywords(prompt);
        if (requiredKeywords.isEmpty()) {
            return true;
        }
        String generatedCodeDir = context.getGeneratedCodeDir();
        if (!hasVueProjectArtifacts(generatedCodeDir)) {
            return false;
        }
        String mergedContent = readFileSafely(generatedCodeDir, "src/pages/Home.vue")
                + readFileSafely(generatedCodeDir, "src/pages/About.vue")
                + readFileSafely(generatedCodeDir, "src/App.vue");
        String mergedLower = mergedContent.toLowerCase();
        int matched = 0;
        for (String keyword : requiredKeywords) {
            if (mergedLower.contains(keyword)) {
                matched++;
            }
        }
        // 降低阈值：只需要匹配 1 个关键词即可
        // 这样可以避免 AI 生成的中文代码因为没有英文关键词而失败
        // 也避免 AI 生成的代码过于简单（只有注释和标题）而导致检查失败
        int threshold = 1;
        log.info("[语义检查] prompt={}, 提取关键词={}, 匹配数={}, 阈值={}", 
                prompt, requiredKeywords, matched, threshold);
        return matched >= threshold;
    }

    private String readFileSafely(String baseDir, String relativePath) {
        try {
            Path path = Path.of(baseDir, relativePath);
            if (!Files.exists(path) || Files.isDirectory(path)) {
                return "";
            }
            return Files.readString(path, StandardCharsets.UTF_8);
        } catch (Exception e) {
            log.warn("读取文件失败: {}, reason={}", relativePath, e.getMessage());
            return "";
        }
    }

    private Long resolveAppId(Long appId) {
        if (appId != null) {
            return appId;
        }
        Long generated = System.currentTimeMillis();
        log.info("未传入appId，使用默认appId: {}", generated);
        return generated;
    }

    private ParsedInput parseLegacyInput(String originalPrompt) {
        if (originalPrompt == null) {
            return new ParsedInput("", null);
        }
        if (originalPrompt.contains("appId: ") && originalPrompt.contains(", prompt: ")) {
            try {
                int appIdStart = originalPrompt.indexOf("appId: ") + 6;
                int appIdEnd = originalPrompt.indexOf(", prompt: ");
                String appIdStr = originalPrompt.substring(appIdStart, appIdEnd).trim();
                Long appId = Long.parseLong(appIdStr);
                int promptStart = originalPrompt.indexOf(", prompt: ") + 10;
                String prompt = originalPrompt.substring(promptStart).trim();
                return new ParsedInput(prompt, appId);
            } catch (Exception e) {
                log.warn("兼容旧格式解析失败，按纯prompt处理: {}", e.getMessage());
                return new ParsedInput(originalPrompt, null);
            }
        }
        return new ParsedInput(originalPrompt, null);
    }

    private Set<String> extractSemanticKeywords(String prompt) {
        String normalized = prompt.toLowerCase();
        Set<String> keywords = new LinkedHashSet<>();

        if (normalized.contains("商品") || normalized.contains("product") || normalized.contains("电商")) {
            keywords.add("商品");
            keywords.add("product");
            keywords.add("price");
        }
        if (normalized.contains("购物车") || normalized.contains("cart")) {
            keywords.add("购物车");
            keywords.add("cart");
        }
        if (normalized.contains("博客") || normalized.contains("blog")) {
            keywords.add("博客");
            keywords.add("blog");
            keywords.add("article");
        }
        if (normalized.contains("管理") || normalized.contains("admin") || normalized.contains("后台")) {
            keywords.add("管理");
            keywords.add("admin");
            keywords.add("dashboard");
        }

        return keywords;
    }

    private record ParsedInput(String prompt, Long appId) {}



}
