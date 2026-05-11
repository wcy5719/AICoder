package com.wc.aicoder.langgraph4j.state;

import com.wc.aicoder.langgraph4j.model.ImageCollectionPlan;
import com.wc.aicoder.langgraph4j.model.ImageResource;
import com.wc.aicoder.langgraph4j.model.QualityResult;
import com.wc.aicoder.model.enums.CodeGenTypeEnum;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bsc.langgraph4j.prebuilt.MessagesState;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor

/*
    这里使用的是LangGraph的工作流的模式开发：
    其中这个类适用于在节点之间进行数据流通的容器，在这种开发模式中所有的数据视为一种动态的状态信息
    这些数据也被称之为工作流上下文
 */
public class WorkflowContext implements Serializable {

    public static final String WORKFLOW_CONTEXT = "workflowContext";

    private String currentStep;//当前执行的步骤

    private String originalPrompt;//用户输入的原始的提示词

    private String imageListStr;//图像列表

    private List<ImageResource> imageList;

    private String enhancedPrompt;//增强版的提示词

    private CodeGenTypeEnum codeGenType;

    private String buildResultDir;

    private QualityResult qualityResult;

    private String errorMessage;

    private String generatedCodeDir;

    private Long appId; // 应用ID

    private ImageCollectionPlan imageCollectionPlan; //图片收集计划

    /*
        并发图片收集的中间结果字段
     */
    private List<ImageResource> diagrams;//
    private List<ImageResource> contentImages; //
    private List<ImageResource> illustration;
    private List<ImageResource> logos;

    @Serial
    private static final long serialVersionUID = 1L;

    public static Map<String,Object> saveContext(WorkflowContext context){//保存当前的上下文呢
        return Map.of(WORKFLOW_CONTEXT,context);
    }

    public static WorkflowContext getContext(MessagesState<String> state){//获取当前的上下文呢
        return (WorkflowContext) state.data().get(WORKFLOW_CONTEXT);
    }


}
