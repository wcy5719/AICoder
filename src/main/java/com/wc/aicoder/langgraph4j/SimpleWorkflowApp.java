package com.wc.aicoder.langgraph4j;

import com.wc.aicoder.langgraph4j.node.*;
import com.wc.aicoder.langgraph4j.state.WorkflowContext;
import lombok.extern.slf4j.Slf4j;
import org.bsc.langgraph4j.CompiledGraph;
import org.bsc.langgraph4j.GraphRepresentation;
import org.bsc.langgraph4j.GraphStateException;
import org.bsc.langgraph4j.NodeOutput;
import org.bsc.langgraph4j.prebuilt.MessagesState;
import org.bsc.langgraph4j.prebuilt.MessagesStateGraph;

import static org.bsc.langgraph4j.StateGraph.END;
import static org.bsc.langgraph4j.StateGraph.START;

@Slf4j
public class SimpleWorkflowApp {

    public static void main(String[] args) throws GraphStateException {
        // 构建工作流
        CompiledGraph<MessagesState<String>> workflow = new MessagesStateGraph<String>()
                .addNode("prompt_enhancer", PromptEnhancerNode.create())
                .addNode("router", RouterNode.create())
                .addEdge(START, "prompt_enhancer")
                .addEdge("prompt_enhancer", "router")
                .addEdge("router", END)
                .compile();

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
    }
}