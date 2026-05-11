package com.wc.aicoder.langgraph4j.node.concurrent;


import com.wc.aicoder.langgraph4j.model.ImageCollectionPlan;
import com.wc.aicoder.langgraph4j.model.ImageResource;
import com.wc.aicoder.langgraph4j.state.WorkflowContext;
import com.wc.aicoder.langgraph4j.tools.MermaidDiagramTool;
import com.wc.aicoder.utils.SpringContextUtil;
import lombok.extern.slf4j.Slf4j;
import org.bsc.langgraph4j.action.AsyncNodeAction;
import org.bsc.langgraph4j.prebuilt.MessagesState;

import java.util.ArrayList;
import java.util.List;

import static org.bsc.langgraph4j.action.AsyncNodeAction.node_async;

@Slf4j
public class DiagramCollectorNode {

    public static AsyncNodeAction<MessagesState<String>> create(){

        return node_async(state -> {

            WorkflowContext context = WorkflowContext.getContext(state);
            List<ImageResource> diagrams = new ArrayList<>();

            try{

                ImageCollectionPlan plan = context.getImageCollectionPlan();
                if(plan != null && plan.getDiagramTasks() != null){
                    MermaidDiagramTool mermaidDiagramTool = SpringContextUtil.getBean(MermaidDiagramTool.class);
                    log.info("开始并发生成架构图,任务数:{}",plan.getDiagramTasks().size());
                    for(ImageCollectionPlan.DiagramTask diagramTask : plan.getDiagramTasks()){
                        List<ImageResource> images = mermaidDiagramTool.generateMermaidDiagram(
                                diagramTask.mermaidCode(), diagramTask.description()
                        );
                        if(images != null && images.size()>0){
                            diagrams.addAll(images);
                        }
                    }
                    log.info("架构图生成完成，共生成{}张图片",diagrams.size());

                }

            }catch (Exception e){
                log.error("架构图生成失败:{}",e.getMessage());
            }
            context.setDiagrams(diagrams);
            context.setCurrentStep("生成架构图");
            return WorkflowContext.saveContext(context);
        });
    }
}
