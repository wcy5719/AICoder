package com.wc.aicoder.langgraph4j;

import com.google.common.graph.Graph;
import com.wc.aicoder.exception.BusinessException;
import com.wc.aicoder.exception.ErrorCode;
import com.wc.aicoder.langgraph4j.model.QualityResult;
import com.wc.aicoder.langgraph4j.node.*;
import com.wc.aicoder.langgraph4j.node.concurrent.*;
import com.wc.aicoder.langgraph4j.state.WorkflowContext;
import com.wc.aicoder.model.enums.CodeGenTypeEnum;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.javassist.compiler.CodeGen;
import org.bsc.langgraph4j.*;
import org.bsc.langgraph4j.prebuilt.MessagesState;
import org.bsc.langgraph4j.prebuilt.MessagesStateGraph;

import java.util.Map;

import static org.bsc.langgraph4j.StateGraph.END;
import static org.bsc.langgraph4j.StateGraph.START;
import static org.bsc.langgraph4j.action.AsyncEdgeAction.edge_async;

@Slf4j
public class CodeGenSubgraphWorkflow {

    private StateGraph<MessagesState<String>> createContentImageSub(){

        try{

            return new MessagesStateGraph<String>()
                    .addNode("content_collect", ContentImageCollectorNode.create())
                    .addEdge(START,"content_collect")
                    .addEdge("content_collect",END);
        }catch (GraphStateException e){

            throw new RuntimeException(e);
        }
    }

    private StateGraph<MessagesState<String>> createIllustrationSubgraph(){

        try{

            return new MessagesStateGraph<String>()
                    .addNode("illustration_collect", IllustrationCollectorNode.create())
                    .addEdge(START,"illustration_collect")
                    .addEdge("illustration_collect",END);

        }catch (GraphStateException e){

            throw new BusinessException(ErrorCode.OPERATION_ERROR,"插画子图创建失败");
        }
    }

    private StateGraph<MessagesState<String>> createDiagramSubgraph(){
        try{

            return new MessagesStateGraph<String>()
                    .addNode("diagram_collect", DiagramCollectorNode.create())
                    .addEdge(START,"diagram_generate")
                    .addEdge("diagram_generate",END);
        }catch (GraphStateException e){

            throw new BusinessException(ErrorCode.OPERATION_ERROR,"创建子图失败");
        }
    }

    private StateGraph<MessagesState<String>> createLogoSubgraph(){

        try{

            return new MessagesStateGraph<String>()
                    .addNode("logo_generate", LogoCollectionNode.create())
                    .addEdge(START,"logo_generate")
                    .addEdge("logo_generate",END);
        }catch (GraphStateException e){

            throw new BusinessException(ErrorCode.OPERATION_ERROR,"Logo子图创建失败");
        }
    }

    public CompiledGraph<MessagesState<String>> createWorkflow(){

        try{

            StateGraph<MessagesState<String>> contentImageSubGraph = createContentImageSub();
            StateGraph<MessagesState<String>> illustrationSubGraph = createIllustrationSubgraph();
            StateGraph<MessagesState<String>> diagramSubGraph = createDiagramSubgraph();
            StateGraph<MessagesState<String>> logoSubGraph = createLogoSubgraph();

            return new MessagesStateGraph<String>()

                    .addNode("image_plan", ImagePlanNode.create())
                    .addNode("prompt_enhancer", PromptEnhancerNode.create())
                    .addNode("router", RouterNode.create())
                    .addNode("code_generator", CodeGeneratorNode.create())
                    .addNode("code_quality_check", CodeQualityCheckNode.create())
                    .addNode("project_builder", ProjectBuilderNode.create())

                    .addNode("content_image_subgraph",contentImageSubGraph)
                    .addNode("illustration_subgraph",illustrationSubGraph)
                    .addNode("diagram_subgraph",diagramSubGraph)
                    .addNode("logo_subgraph",logoSubGraph)

                    .addNode("image_aggregator",ImageAggregatorNode.create())

                    .addEdge(START,"image_plan")

                    .addEdge("image_plan","content_image_subgraph")
                    .addEdge("image_plan","illustration_subgraph")
                    .addEdge("image_plan","diagram_subgraph")
                    .addEdge("image_plan","logo_subgraph")

                    .addEdge("content_image_subgraph","image_aggregator")
                    .addEdge("illustration_subgraph","image_aggregator")
                    .addEdge("diagram_subgraph","image_aggregator")
                    .addEdge("logo_subgraph","image_aggregator")

                    .addEdge("image_aggregator","prompt_enhancer")
                    .addEdge("prompt_enhancer","router")
                    .addEdge("router","code_generator")
                    .addEdge("code_generator","code_quality_check")

                    .addConditionalEdges("code_quality_check",
                            edge_async(this :: routeAfterQualityCheck),
                            Map.of(
                                    "bulid","project_builder",
                                    "skip_build",END,
                                    "fail","code_generator"
                            ))
                    .addEdge("project_builder",END)
                    .compile();

        }catch (GraphStateException e){

            throw new BusinessException(ErrorCode.OPERATION_ERROR,"子图工作流创建失败");
        }

    }
    private String routeAfterQualityCheck(MessagesState<String> state){

        WorkflowContext context = WorkflowContext.getContext(state);
        QualityResult qualityResult = context.getQualityResult();
        if(qualityResult==null || !qualityResult.getIsValid()){

            log.error("代码质检失败，需要重新生成代码");
            return "fail";
        }

        log.info("代码质检通过，继续后续流程");
        CodeGenTypeEnum genTypeEnum = context.getCodeGenType();

        if(genTypeEnum == CodeGenTypeEnum.VUE_PROJECT){
            return "buidl";
        }else {
            return "skip_build";
        }

    }

    public WorkflowContext executeWorkflow(String originalPrompt){

        CompiledGraph<MessagesState<String>> workflow = createWorkflow();

        WorkflowContext initialContext = WorkflowContext.builder()
                .originalPrompt(originalPrompt)
                .currentStep("初始化")
                .build();

        GraphRepresentation graph = workflow.getGraph(GraphRepresentation.Type.MERMAID);
        log.info("子图工作流图：\n",graph.content());
        log.info("开始执行子图代码生成工作流");

        WorkflowContext finalContext = null;
        int stepCounter = 1;

        for(NodeOutput<MessagesState<String>> step : workflow.stream(

                Map.of(WorkflowContext.WORKFLOW_CONTEXT,initialContext))){

            log.info("=====第{}步完成========",stepCounter);
            WorkflowContext currentContext = WorkflowContext.getContext(step.state());
            if(currentContext != null){

                finalContext = currentContext;
                log.info("当前步骤上下文 :{}",currentContext);
            }
            stepCounter++;
        }
        log.info("子图代码生成工作流执行完成！！");
        return finalContext;
    }
}
