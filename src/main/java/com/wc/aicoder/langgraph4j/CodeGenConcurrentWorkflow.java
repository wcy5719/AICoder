package com.wc.aicoder.langgraph4j;

import cn.hutool.core.thread.ExecutorBuilder;
import cn.hutool.core.thread.ThreadFactoryBuilder;
import com.wc.aicoder.exception.BusinessException;
import com.wc.aicoder.exception.ErrorCode;
import com.wc.aicoder.langgraph4j.model.QualityResult;
import com.wc.aicoder.langgraph4j.node.CodeGeneratorNode;
import com.wc.aicoder.langgraph4j.node.PromptEnhancerNode;
import com.wc.aicoder.langgraph4j.node.RouterNode;
import com.wc.aicoder.langgraph4j.node.concurrent.DiagramCollectorNode;
import com.wc.aicoder.langgraph4j.node.concurrent.ImageAggregatorNode;
import com.wc.aicoder.langgraph4j.node.concurrent.ImagePlanNode;
import com.wc.aicoder.langgraph4j.state.WorkflowContext;
import com.wc.aicoder.model.enums.CodeGenTypeEnum;
import org.apache.hc.core5.http.impl.nio.MessageState;
import org.apache.tomcat.util.threads.TaskThreadFactory;
import org.bsc.langgraph4j.*;
import org.bsc.langgraph4j.prebuilt.MessagesState;
import org.bsc.langgraph4j.prebuilt.MessagesStateGraph;

import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;

import static org.bsc.langgraph4j.StateGraph.END;
import static org.bsc.langgraph4j.action.AsyncEdgeAction.edge_async;

import static org.bsc.langgraph4j.action.AsyncEdgeAction.edge_async;
import static reactor.netty.http.HttpConnectionLiveness.log;

public class CodeGenConcurrentWorkflow {//代码生成的同时的并发工作流：也就是图片收集工作流

    public CompiledGraph<MessagesState<String>> createWorkflow(){

        try{

            return new MessagesStateGraph<String>()

                    //添加节点
                    .addNode("image_plan", ImagePlanNode.create())
                    .addNode("prompt_enhancer", PromptEnhancerNode.create())
                    .addNode("router", RouterNode.create())
                    .addNode("code_generator", CodeGeneratorNode.create())
                    .addNode("logo_collector", DiagramCollectorNode.create())
                    .addNode("image_aggregator", ImageAggregatorNode.create())

                    //添加边：注意起始节点都是plan：这就是并发节点工作
                    .addEdge("image_plan","content_image_collector")
                    .addEdge("image_plan","illustration_collector")
                    .addEdge("image_plan","diagram_collector")
                    .addEdge("image_plan","logo_collector")

                    //刚刚是并发，将结果都汇聚到聚合器
                    .addEdge("content_image_collector","image_aggregator")
                    .addEdge("illustration_collector","image_aggregator")
                    .addEdge("diagram_collector","image_aggregator")
                    .addEdge("logo_collector","image_aggregator")

                    //然后继续将串流行程进行下去
                    .addEdge("image_aggregator","prompt_enhancer")
                    .addEdge("prompt_enhancer","router")
                    .addEdge("router","code_generator")
                    .addEdge("code_generator","code_quality_check")

                    //质检条件边
                    .addConditionalEdges("code_quality_check",
                            edge_async(this :: routeAfterQualiryCheck),
                            Map.of(
                                    "build","project_builder",
                                    "skip_build",END,
                                    "fail","code_generator"
                                    ))
                    .addEdge("project_builder",END)
                    .compile();

        }catch (GraphStateException e){
            throw new BusinessException(ErrorCode.OPERATION_ERROR,"并发工作流创建失败");
        }
    }

    /*
    执行并发工作流
     */
    public WorkflowContext executeWorkflow(String originalPrompt){

        CompiledGraph<MessagesState<String>> workflow = createWorkflow();
        WorkflowContext initialContext = WorkflowContext.builder()
                .originalPrompt(originalPrompt)
                .currentStep("初始化")
                .build();

        GraphRepresentation graph = workflow.getGraph(GraphRepresentation.Type.MERMAID);
        log.info("并发工作流的图:\n{}",graph.content());
        log.info("开始执行并发代码生成工作流");
        WorkflowContext finalContext = null;

        int stepCounter = 1;

        ExecutorService pool = ExecutorBuilder.create()
                .setCorePoolSize(10)
                .setMaxPoolSize(20)
                .setWorkQueue(new LinkedBlockingQueue<>(100))
                .setThreadFactory(ThreadFactoryBuilder.create().setNamePrefix("Parallel-Image-Collect").build())
                .build();

        RunnableConfig runnableConfig = RunnableConfig.builder()
                .addParallelNodeExecutor("image_plan",pool)
                .build();

        for(NodeOutput<MessagesState<String>> step : workflow.stream(
                Map.of(WorkflowContext.WORKFLOW_CONTEXT,initialContext),
                runnableConfig
        )){

            log.info("-----第{}步完成------",stepCounter);
            WorkflowContext currentContext = WorkflowContext.getContext(step.state());
            if(currentContext!=null){
                finalContext = currentContext;
                log.info("当前步骤上下文：{}",currentContext);
            }

            stepCounter++;
        }
        log.info("并发代码生成工作流完成");
        return finalContext;
    }

    private String routeAfterQualiryCheck(MessagesState<String> state){//路由函数：根据质检结果进行下一步

        WorkflowContext context = WorkflowContext.getContext(state);
        QualityResult qualityResult = context.getQualityResult();

        if(qualityResult==null || !qualityResult.getIsValid()){

            log.error("代码质检失败，需要重新生成代码");
            return "fail";
        }

        log.info("代码质检通过,继续后续的流程");
        CodeGenTypeEnum generationType = context.getCodeGenType();
        if(generationType == CodeGenTypeEnum.VUE_PROJECT){

            return "build";
        }else{

            return "skip_build";
        }

    }


}
