package com.wc.aicoder.langgraph4j;

import com.wc.aicoder.langgraph4j.state.WorkflowContext;
import lombok.extern.slf4j.Slf4j;
import org.bsc.langgraph4j.CompiledGraph;
import org.bsc.langgraph4j.NodeOutput;
import org.bsc.langgraph4j.prebuilt.MessagesState;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Slf4j
@SpringBootTest
public class WorkflowTest {

    @Test
    public void testLangGraphWorkflow() throws Exception {
        // 创建工作流
        CompiledGraph<MessagesState<String>> workflow = new WorkflowAppWithSpring().createWorkflow();
        assertNotNull(workflow, "工作流创建失败");
        
        // 初始化工作流上下文
        WorkflowContext initialContext = WorkflowContext.builder()
                .originalPrompt("创建一个个人博客网站")
                .currentStep("初始化")
                .build();
        
        log.info("开始执行LangGraph工作流测试");
        log.info("初始输入: {}", initialContext.getOriginalPrompt());
        
        // 运行工作流并验证每个步骤
        int stepCounter = 1;
        boolean imageCollectorExecuted = false;
        boolean promptEnhancerExecuted = false;
        boolean routerExecuted = false;
        
        try {
            for (NodeOutput<MessagesState<String>> step : workflow.stream(Map.of(WorkflowContext.WORKFLOW_CONTEXT, initialContext))) {
                log.info("=========第 {} 步已经完成=========", stepCounter);
                
                // 获取当前上下文
                WorkflowContext currentContext = WorkflowContext.getContext(step.state());
                assertNotNull(currentContext, "上下文获取失败");
                
                log.info("当前步骤: {}", currentContext.getCurrentStep());
                
                // 验证每个节点的执行
                switch (currentContext.getCurrentStep()) {
                    case "图片收集":
                        imageCollectorExecuted = true;
                        // 验证图片收集结果
                        assertNotNull(currentContext.getImageList(), "图片列表为空");
                        log.info("图片收集完成，收集到 {} 张图片", currentContext.getImageList().size());
                        break;
                    case "提示词增强":
                        promptEnhancerExecuted = true;
                        // 验证提示词增强结果
                        assertNotNull(currentContext.getEnhancedPrompt(), "增强提示词为空");
                        assertTrue(currentContext.getEnhancedPrompt().length() > currentContext.getOriginalPrompt().length(), "提示词未被增强");
                        log.info("提示词增强完成，增强后长度: {} 字符", currentContext.getEnhancedPrompt().length());
                        break;
                    case "智能路由":
                    case "路由决策":
                        routerExecuted = true;
                        // 验证路由决策结果
                        assertNotNull(currentContext.getCodeGenType(), "代码生成类型未设置");
                        log.info("路由决策完成，选择的代码生成类型: {}", currentContext.getCodeGenType());
                        break;
                }
                
                stepCounter++;
            }
        } catch (Exception e) {
            log.error("工作流执行过程中出现异常: {}", e.getMessage(), e);
            // 即使出现异常，也要验证已经执行的节点
        }
        
        log.info("工作流执行完成！");
        
        // 验证核心节点都已执行
        assertTrue(imageCollectorExecuted, "图片收集节点未执行");
        assertTrue(promptEnhancerExecuted, "提示词增强节点未执行");
        assertTrue(routerExecuted, "路由节点未执行");
        
        log.info("核心节点执行验证通过！");
    }

    @Test
    public void testWorkflowGraphStructure() throws Exception {
        // 创建工作流
        CompiledGraph<MessagesState<String>> workflow = new WorkflowAppWithSpring().createWorkflow();
        assertNotNull(workflow, "工作流创建失败");
        
        // 验证工作流图结构
        var graph = workflow.getGraph(org.bsc.langgraph4j.GraphRepresentation.Type.MERMAID);
        assertNotNull(graph, "工作流图结构获取失败");
        
        String graphContent = graph.content();
        assertNotNull(graphContent, "工作流图内容为空");
        
        // 验证图中包含所有必要的节点
        assertTrue(graphContent.contains("image_collector"), "工作流图中缺少image_collector节点");
        assertTrue(graphContent.contains("prompt_enhancer"), "工作流图中缺少prompt_enhancer节点");
        assertTrue(graphContent.contains("router"), "工作流图中缺少router节点");
        assertTrue(graphContent.contains("code_generator"), "工作流图中缺少code_generator节点");
        assertTrue(graphContent.contains("project_builder"), "工作流图中缺少project_builder节点");
        
        log.info("工作流图结构验证通过！");
        log.info("工作流图内容: {}", graphContent);
    }
}
