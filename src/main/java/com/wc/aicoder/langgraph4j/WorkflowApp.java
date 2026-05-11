package com.wc.aicoder.langgraph4j;

import com.alibaba.dashscope.threads.messages.Messages;
import com.google.common.graph.Graph;
import com.wc.aicoder.langgraph4j.node.*;
import com.wc.aicoder.langgraph4j.state.WorkflowContext;
import lombok.extern.slf4j.Slf4j;
import org.bsc.langgraph4j.CompiledGraph;
import org.bsc.langgraph4j.GraphRepresentation;
import org.bsc.langgraph4j.GraphStateException;
import org.bsc.langgraph4j.NodeOutput;
import org.bsc.langgraph4j.prebuilt.MessagesState;
import org.bsc.langgraph4j.prebuilt.MessagesStateGraph;

import java.util.Map;

import static org.bsc.langgraph4j.StateGraph.END;
import static org.bsc.langgraph4j.StateGraph.START;

@Slf4j
public class WorkflowApp { //这就是对整个工作流的一个应用了

    public static void main(String[] args)  throws GraphStateException {

        CompiledGraph<MessagesState<String>> workflow = new MessagesStateGraph<String>() //首先从框架中生成一个空白的工作流

                //然后添加工作流的节点：也就是指定工作具体流程
                .addNode("image_collector", ImageCollectorNode.create())
                .addNode("prompt_enhancer", PromptEnhancerNode.create())
                .addNode("router", RouterNode.create())
                .addNode("code_generator", CodeGeneratorNode.create())
                .addNode("project_builder", ProjectBuilderNode.create())

                //添加边界：指定动作节点的发生顺序
                .addEdge(START,"image_collector")
                .addEdge("image_collector","prompt_enhancer")
                .addEdge("prompt_enhancer","router")
                .addEdge("router","code_generator")
                .addEdge("code_generator","project_builder")
                .addEdge("project_builder",END)
                .compile();//执行编译，于是得到了一个应用于这个项目的一个工作流

        WorkflowContext initialContext = WorkflowContext.builder()//初始化一个开始的工作流上下文
                .originalPrompt("创建一个wc的个人博客")
                .currentStep("初始化")
                .build();
        log.info("初始输入: {}", initialContext.getOriginalPrompt()); //将上下文放入工作流作为初始数据：用户的初始提示词
        log.info("开始执行工作流");

        GraphRepresentation graph = workflow.getGraph(GraphRepresentation.Type.MERMAID);//可以提前生成工作流的图表，反正两者也是差不多一种东西，不过是不同的表现形式
        log.info("工作流：{}",graph.content());

        int stepCounter = 1;//记录步数，用于日志中打印当前执行的具体哪一步
        for(NodeOutput<MessagesState<String>> step : workflow.stream(Map.of(WorkflowContext.WORKFLOW_CONTEXT,initialContext))) {//运行工作流
            log.info("=========第 {} 步已经完成=========", stepCounter);
            WorkflowContext currentContext = WorkflowContext.getContext(step.state());//得到当前的工作流上下文：也即是节点处理后的数据
            if(currentContext != null) {
                log.info("当前步骤上下文:{}",currentContext);
            }
            stepCounter++;//则继续进步
        }
        log.info("当前工作流执行完成！！！！");//遍历完整的工作流以后工作结束了，输出结束日志
    }
}
