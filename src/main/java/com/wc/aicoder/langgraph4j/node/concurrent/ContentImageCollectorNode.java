package com.wc.aicoder.langgraph4j.node.concurrent;

import com.wc.aicoder.langgraph4j.model.ImageCollectionPlan;
import com.wc.aicoder.langgraph4j.model.ImageResource;
import com.wc.aicoder.langgraph4j.state.WorkflowContext;
import com.wc.aicoder.langgraph4j.tools.ImageSearchTool;
import com.wc.aicoder.utils.SpringContextUtil;
import lombok.extern.slf4j.Slf4j;
import org.bsc.langgraph4j.action.AsyncNodeAction;
import org.bsc.langgraph4j.prebuilt.MessagesState;

import java.util.ArrayList;
import java.util.List;

import static org.bsc.langgraph4j.action.AsyncNodeAction.node_async;

@Slf4j
public class ContentImageCollectorNode {

    public static AsyncNodeAction<MessagesState<String>> create(){

        return node_async(state -> {

            WorkflowContext context = WorkflowContext.getContext(state);
            List<ImageResource> contentImages = new ArrayList<>();

            try{

                ImageCollectionPlan plan = context.getImageCollectionPlan();
                if(plan != null && plan.getContentImageTasks() != null){

                    ImageSearchTool imageSearchTool = SpringContextUtil.getBean(ImageSearchTool.class);
                    log.info("开始并发收集内容图片，任务数：{}",plan.getContentImageTasks().size());
                    for(ImageCollectionPlan.ImageSearchTask task : plan.getContentImageTasks()){

                        List<ImageResource> images = imageSearchTool.searchContentImages(task.query());
                        if(images != null && !images.isEmpty()){

                            contentImages.addAll(images);
                        }

                        log.info("图片收集完毕，共收集到{}张图片",contentImages.size());

                    }
                }
            }catch (Exception e){

                log.error("图片内容手机失败：{}",e.getMessage());
            }

            context.setContentImages(contentImages);
            context.setCurrentStep("内容图片收集");
            return WorkflowContext.saveContext(context);
        });
    }
}
