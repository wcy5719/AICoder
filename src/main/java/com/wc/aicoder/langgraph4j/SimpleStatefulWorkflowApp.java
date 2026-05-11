package com.wc.aicoder.langgraph4j;

import com.wc.aicoder.langgraph4j.state.WorkflowContext;
import lombok.extern.slf4j.Slf4j;
import org.bsc.langgraph4j.CompiledGraph;
import org.bsc.langgraph4j.GraphRepresentation;
import org.bsc.langgraph4j.GraphStateException;
import org.bsc.langgraph4j.NodeOutput;
import org.bsc.langgraph4j.action.AsyncNodeAction;
import org.bsc.langgraph4j.prebuilt.MessagesState;
import org.bsc.langgraph4j.prebuilt.MessagesStateGraph;

import java.util.Map;

import static org.bsc.langgraph4j.action.AsyncNodeAction.node_async;
import static org.bsc.langgraph4j.StateGraph.END;
import static org.bsc.langgraph4j.StateGraph.START;
import static org.bsc.langgraph4j.action.AsyncNodeAction.node_async;

@Slf4j
public class SimpleStatefulWorkflowApp {

    static AsyncNodeAction<MessagesState<String>> makeStatefulNode(String nodeName,String message){

        return node_async(state -> {
            WorkflowContext context = WorkflowContext.getContext(state);
            log.info("执行节点:{} - {}",nodeName,message);
            if(context != null){

                context.setCurrentStep(nodeName);
            }

            return WorkflowContext.saveContext(context);
        });
    }

    public static void main(String[] args) throws GraphStateException {

        CompiledGraph<MessagesState<String>> workflow = new MessagesStateGraph<String>()
                .addNode("image_collector",makeStatefulNode("image_collector","获取图片素材"))
                .addNode("prompt_enhancer",makeStatefulNode("router","智能路由选择"))
                .addNode("router",makeStatefulNode("router","智能路由选择"))
                .addNode("code_generator",makeStatefulNode("code_generator","网站代码生成"))
                .addNode("project_builder",makeStatefulNode("project_builder","项目建构"))

                .addEdge(START,"image_collector")
                .addEdge("image_collector","prompt_enhancer")
                .addEdge("prompt_enhancer","router")
                .addEdge("router","code_generator")
                .addEdge("code_generator","project_builder")
                .addEdge("project_builder",END)

                .compile();

        WorkflowContext initialContext = WorkflowContext.builder()
                .originalPrompt("创建一个个人博客")
                .currentStep("初始化")
                .build();

        log.info("出事输入:{}",initialContext.getOriginalPrompt());
        log.info("开始执行工作流");

        GraphRepresentation graph = workflow.getGraph(GraphRepresentation.Type.MERMAID);
        log.info("工作流图：\n{}",graph.content());

        int stepCounter = 1;
        for(NodeOutput<MessagesState<String>> step : workflow.stream(Map.of(WorkflowContext.WORKFLOW_CONTEXT,initialContext))) {

            log.info("-----第{}步完成------", stepCounter);

            WorkflowContext currentContext = WorkflowContext.getContext(step.state());
            if(currentContext != null) {
                log.info("当前步骤上下文:{}",currentContext);
            }
            stepCounter++;
        }
        log.info("工作流执行完成");


    }
}
