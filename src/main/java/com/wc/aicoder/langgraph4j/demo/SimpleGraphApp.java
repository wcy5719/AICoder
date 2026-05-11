package com.wc.aicoder.langgraph4j.demo;


import org.bsc.langgraph4j.GraphStateException;
import org.bsc.langgraph4j.StateGraph;

import org.bsc.langgraph4j.GraphRepresentation;
import org.bsc.langgraph4j.StateGraph;
import org.bsc.langgraph4j.GraphStateException;

import java.util.Map;

import static java.util.function.Function.identity;
import static org.bsc.langgraph4j.action.AsyncNodeAction.node_async;
import static org.bsc.langgraph4j.StateGraph.START;
import static org.bsc.langgraph4j.StateGraph.END;

import static org.bsc.langgraph4j.action.AsyncNodeAction.node_async;

/*
    建立一个简单的节点工作流应用
 */

public class SimpleGraphApp { //综合节点的图应用

    public static void main(String[] args) throws GraphStateException {

        /*
            运用工作流模式的一个简单实例：通过打招呼节点和响应节点来进行基本工作流应用
         */
        GreeterNode greeterNode = new GreeterNode();//打招呼节点
        ResponderNode responderNode = new ResponderNode();//响应节点

        var stateGraph = new StateGraph<>(SimpleState.SCHEMA,initData -> new SimpleState(initData))//新建流程图
                /*
                    通过Edge定义点到点的链接
                 */
                .addNode("greeter",node_async(greeterNode))
                .addNode("responder",node_async(responderNode))
                .addEdge(START,"greeter")
                .addEdge("greeter","responder")
                .addEdge("responder",END);

        var compliedGraph = stateGraph.compile();//检查编译是否通过

        GraphRepresentation graphRepresentation = stateGraph.getGraph(GraphRepresentation.Type.MERMAID,"demo");//将刚刚的过程制图
        System.out.println(graphRepresentation.toString());//输出string格式的图

        for(var item : compliedGraph.stream(Map.of(SimpleState.MESSAGE_KEY,"lets go!!!!!!"))){//执行工作流

            System.out.println(item.toString());//打印每一步的执行结果1
        }


    }
}
