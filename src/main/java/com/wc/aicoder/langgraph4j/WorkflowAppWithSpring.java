package com.wc.aicoder.langgraph4j;

import com.wc.aicoder.AiCoderApplication;
import com.wc.aicoder.langgraph4j.node.CodeGeneratorNode;
import com.wc.aicoder.langgraph4j.node.ImageCollectorNode;
import com.wc.aicoder.langgraph4j.node.ProjectBuilderNode;
import com.wc.aicoder.langgraph4j.node.PromptEnhancerNode;
import com.wc.aicoder.langgraph4j.node.RouterNode;
import com.wc.aicoder.langgraph4j.state.WorkflowContext;
import lombok.extern.slf4j.Slf4j;
import org.bsc.langgraph4j.CompiledGraph;
import org.bsc.langgraph4j.GraphRepresentation;
import org.bsc.langgraph4j.GraphStateException;
import org.bsc.langgraph4j.NodeOutput;
import org.bsc.langgraph4j.prebuilt.MessagesState;
import org.bsc.langgraph4j.prebuilt.MessagesStateGraph;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;

import static org.bsc.langgraph4j.StateGraph.END;
import static org.bsc.langgraph4j.StateGraph.START;

@Slf4j
public class WorkflowAppWithSpring {

    public CompiledGraph<MessagesState<String>> createWorkflow() throws GraphStateException {
        // 构建工作流
        return new MessagesStateGraph<String>()
                .addNode("image_collector", ImageCollectorNode.create())
                .addNode("prompt_enhancer", PromptEnhancerNode.create())
                .addNode("router", RouterNode.create())
                .addNode("code_generator", CodeGeneratorNode.create())
                .addNode("project_builder", ProjectBuilderNode.create())
                .addEdge(START, "image_collector")
                .addEdge("image_collector", "prompt_enhancer")
                .addEdge("prompt_enhancer", "router")
                .addEdge("router", "code_generator")
                .addEdge("code_generator", "project_builder")
                .addEdge("project_builder", END)
                .compile();
    }

    public static void main(String[] args) throws GraphStateException {
        // 启动Spring Boot应用
        ConfigurableApplicationContext context = SpringApplication.run(AiCoderApplication.class, args);
        
        try {
            // 构建工作流
            CompiledGraph<MessagesState<String>> workflow = new WorkflowAppWithSpring().createWorkflow();

            // 初始化上下文
            WorkflowContext initialContext = WorkflowContext.builder()
                    .originalPrompt("创建一个wc的个人博客")
                    .currentStep("初始化")
                    .build();
            log.info("初始输入: {}", initialContext.getOriginalPrompt());
            log.info("开始执行工作流");

            // 打印工作流图表
            GraphRepresentation graph = workflow.getGraph(GraphRepresentation.Type.MERMAID);
            log.info("工作流：{}", graph.content());

            // 执行工作流
            int stepCounter = 1;
            for (NodeOutput<MessagesState<String>> step : workflow.stream(WorkflowContext.saveContext(initialContext))) {
                log.info("=========第 {} 步已经完成=========", stepCounter);
                WorkflowContext currentContext = WorkflowContext.getContext(step.state());
                if (currentContext != null) {
                    log.info("当前步骤上下文:{}", currentContext);
                }
                stepCounter++;
            }
            log.info("当前工作流执行完成！！！！");
        } finally {
            // 关闭Spring Boot应用
            context.close();
        }
    }
}