package com.wc.aicoder.langgraph4j;

import com.wc.aicoder.langgraph4j.node.ProjectBuilderNode;
import com.wc.aicoder.langgraph4j.state.WorkflowContext;
import com.wc.aicoder.model.enums.CodeGenTypeEnum;
import lombok.extern.slf4j.Slf4j;
import org.bsc.langgraph4j.CompiledGraph;
import org.bsc.langgraph4j.prebuilt.MessagesState;
import org.bsc.langgraph4j.prebuilt.MessagesStateGraph;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.bsc.langgraph4j.StateGraph.END;
import static org.bsc.langgraph4j.StateGraph.START;

@Slf4j
@SpringBootTest
public class ProjectBuilderTest {

    @Test
    public void testHtmlProjectBuild() throws Exception {
        // 创建HTML项目构建测试
        log.info("开始测试HTML项目构建");
        
        // 构建工作流，只包含project_builder节点
        CompiledGraph<MessagesState<String>> workflow = new MessagesStateGraph<String>()
                .addNode("project_builder", ProjectBuilderNode.create())
                .addEdge(START, "project_builder")
                .addEdge("project_builder", END)
                .compile();
        
        assertNotNull(workflow, "工作流创建失败");
        
        // 初始化工作流上下文
        WorkflowContext initialContext = WorkflowContext.builder()
                .originalPrompt("创建一个个人博客网站")
                .currentStep("初始化")
                .generatedCodeDir("/tmp/test/html_project")
                .codeGenType(CodeGenTypeEnum.HTML)
                .build();
        
        log.info("执行HTML项目构建工作流");
        
        // 执行工作流
        for (var step : workflow.stream(WorkflowContext.saveContext(initialContext))) {
            WorkflowContext currentContext = WorkflowContext.getContext(step.state());
            assertNotNull(currentContext, "上下文获取失败");
            
            log.info("当前步骤: {}", currentContext.getCurrentStep());
            log.info("构建结果目录: {}", currentContext.getBuildResultDir());
        }
        
        log.info("HTML项目构建测试成功！");
    }

    @Test
    public void testMultiFileProjectBuild() throws Exception {
        // 创建多文件项目构建测试
        log.info("开始测试多文件项目构建");
        
        // 构建工作流，只包含project_builder节点
        CompiledGraph<MessagesState<String>> workflow = new MessagesStateGraph<String>()
                .addNode("project_builder", ProjectBuilderNode.create())
                .addEdge(START, "project_builder")
                .addEdge("project_builder", END)
                .compile();
        
        assertNotNull(workflow, "工作流创建失败");
        
        // 初始化工作流上下文
        WorkflowContext initialContext = WorkflowContext.builder()
                .originalPrompt("创建一个个人博客网站")
                .currentStep("初始化")
                .generatedCodeDir("/tmp/test/multi_file_project")
                .codeGenType(CodeGenTypeEnum.MULTI_FILE)
                .build();
        
        log.info("执行多文件项目构建工作流");
        
        // 执行工作流
        for (var step : workflow.stream(WorkflowContext.saveContext(initialContext))) {
            WorkflowContext currentContext = WorkflowContext.getContext(step.state());
            assertNotNull(currentContext, "上下文获取失败");
            
            log.info("当前步骤: {}", currentContext.getCurrentStep());
            log.info("构建结果目录: {}", currentContext.getBuildResultDir());
        }
        
        log.info("多文件项目构建测试成功！");
    }

    @Test
    public void testVueProjectBuild() throws Exception {
        // 创建Vue项目构建测试
        log.info("开始测试Vue项目构建");
        
        // 构建工作流，只包含project_builder节点
        CompiledGraph<MessagesState<String>> workflow = new MessagesStateGraph<String>()
                .addNode("project_builder", ProjectBuilderNode.create())
                .addEdge(START, "project_builder")
                .addEdge("project_builder", END)
                .compile();
        
        assertNotNull(workflow, "工作流创建失败");
        
        // 初始化工作流上下文
        String vueProjectDir = "/tmp/test/vue_project";
        WorkflowContext initialContext = WorkflowContext.builder()
                .originalPrompt("创建一个个人博客网站")
                .currentStep("初始化")
                .generatedCodeDir(vueProjectDir)
                .codeGenType(CodeGenTypeEnum.VUE_PROJECT)
                .build();
        
        log.info("执行Vue项目构建工作流");
        
        // 执行工作流
        for (var step : workflow.stream(WorkflowContext.saveContext(initialContext))) {
            WorkflowContext currentContext = WorkflowContext.getContext(step.state());
            assertNotNull(currentContext, "上下文获取失败");
            
            log.info("当前步骤: {}", currentContext.getCurrentStep());
            log.info("构建结果目录: {}", currentContext.getBuildResultDir());
        }
        
        log.info("Vue项目构建测试成功！");
    }
}
