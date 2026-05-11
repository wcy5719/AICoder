package com.wc.aicoder.langgraph4j.node.concurrent;

import com.wc.aicoder.langgraph4j.model.ImageResource;
import com.wc.aicoder.langgraph4j.state.WorkflowContext;
import lombok.extern.slf4j.Slf4j;
import org.bsc.langgraph4j.action.AsyncNodeAction;
import org.bsc.langgraph4j.prebuilt.MessagesState;

import java.util.ArrayList;
import java.util.List;

import static org.bsc.langgraph4j.action.AsyncNodeAction.node_async;

@Slf4j
public class ImageAggregatorNode {

    public static AsyncNodeAction<MessagesState<String>> create(){

        return node_async(state -> {

            WorkflowContext context = WorkflowContext.getContext(state);
            List<ImageResource> allImages = new ArrayList<>();
            log.info("开始聚合并发收集的图片");

            if(context.getContentImages() != null && !context.getContentImages().isEmpty()){
                allImages.addAll(context.getContentImages());
            }

            if(context.getIllustration() != null && !context.getIllustration().isEmpty()){
                allImages.addAll(context.getIllustration());
            }
            if(context.getDiagrams() != null && !context.getDiagrams().isEmpty()){
                allImages.addAll(context.getDiagrams());
            }
            if(context.getLogos() != null && !context.getLogos().isEmpty()){
                allImages.addAll(context.getLogos());
            }
            log.info("图片聚合完成，总共{}张图片",allImages.size());
            context.setImageList(allImages);
            context.setCurrentStep("图片聚合");
            return WorkflowContext.saveContext(context);
        });
    }
}
