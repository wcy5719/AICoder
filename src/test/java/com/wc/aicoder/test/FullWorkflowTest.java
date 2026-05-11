package com.wc.aicoder.test;

import com.wc.aicoder.langgraph4j.state.WorkflowContext;
import com.wc.aicoder.model.enums.CodeGenTypeEnum;
import com.wc.aicoder.langgraph4j.node.PromptEnhancerNode;
import com.wc.aicoder.langgraph4j.node.CodeGeneratorNode;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.bsc.langgraph4j.prebuilt.MessagesState;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Slf4j
@SpringBootTest
public class FullWorkflowTest {

    @Test
    public void testFullWorkflow() {
        // 构建测试提示词
        String originalPrompt = "一个简单的商品vue";
        
        // 创建工作流上下文
        WorkflowContext context = new WorkflowContext();
        context.setOriginalPrompt(originalPrompt);
        context.setCodeGenType(CodeGenTypeEnum.VUE_PROJECT);
        context.setAppId(123456789L);
        
        // 保存上下文到Map
        Map<String, Object> contextMap = WorkflowContext.saveContext(context);
        
        // 创建MessagesState
        MessagesState<String> messagesState = new MessagesState<>(contextMap);
        
        // 执行提示词增强节点
        log.info("执行提示词增强节点...");
        CompletableFuture<Map<String, Object>> promptEnhancerResult = PromptEnhancerNode.create().apply(messagesState);
        Map<String, Object> resultMap = promptEnhancerResult.join();
        WorkflowContext enhancedContext = (WorkflowContext) resultMap.get(WorkflowContext.WORKFLOW_CONTEXT);
        log.info("增强后的提示词: {}", enhancedContext.getEnhancedPrompt());
        
        // 执行代码生成节点
        log.info("执行代码生成节点...");
        Map<String, Object> enhancedContextMap = WorkflowContext.saveContext(enhancedContext);
        MessagesState<String> enhancedMessagesState = new MessagesState<>(enhancedContextMap);
        CompletableFuture<Map<String, Object>> codeGeneratorResult = CodeGeneratorNode.create().apply(enhancedMessagesState);
        Map<String, Object> finalResultMap = codeGeneratorResult.join();
        WorkflowContext finalContext = (WorkflowContext) finalResultMap.get(WorkflowContext.WORKFLOW_CONTEXT);
        log.info("生成目录: {}", finalContext.getGeneratedCodeDir());
        
        // 验证生成的项目
        log.info("验证生成的项目...");
        log.info("工作流执行完成！");
    }
}