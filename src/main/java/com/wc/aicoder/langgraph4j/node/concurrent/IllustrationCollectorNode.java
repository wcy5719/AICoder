package com.wc.aicoder.langgraph4j.node.concurrent;

import cn.hutool.extra.spring.SpringUtil;
import com.wc.aicoder.langgraph4j.model.ImageCollectionPlan;
import com.wc.aicoder.langgraph4j.model.ImageResource;
import com.wc.aicoder.langgraph4j.state.WorkflowContext;
import com.wc.aicoder.langgraph4j.tools.UndrawIllustrationTool;
import lombok.extern.slf4j.Slf4j;
import org.bsc.langgraph4j.action.AsyncNodeAction;
import org.bsc.langgraph4j.prebuilt.MessagesState;

import java.util.ArrayList;
import java.util.List;

import static org.bsc.langgraph4j.action.AsyncNodeAction.node_async;

@Slf4j
public class IllustrationCollectorNode {

    public static AsyncNodeAction<MessagesState<String>> create(){

        return node_async(state -> {

            WorkflowContext context = WorkflowContext.getContext(state);

            List<ImageResource> illustrations = new ArrayList<>();

            try{

                ImageCollectionPlan plan = context.getImageCollectionPlan();
                if(plan != null && plan.getIllustrationTasks() != null){

                    UndrawIllustrationTool illustrationTool = SpringUtil.getBean(UndrawIllustrationTool.class);//只要获取到了额工具类，就可以说任务已经开始了
                    log.info("开始并发手机插画图片，任务数:{}",plan.getIllustrationTasks().size());
                    for(ImageCollectionPlan.IllustrationTask illustrationTask : plan.getIllustrationTasks()){

                        List<ImageResource> images = illustrationTool.searchIllustrations(illustrationTask.query());
                        if(images!=null&&images.size()>0){

                            illustrations.addAll(images);
                        }
                    }
                    log.info("插画图片收集完成，共收集到{}张图片",illustrations.size());
                }
            }catch (Exception e){

                log.error("插画图片收集失败：{}",e.getMessage(),e);
            }

            context.setIllustration(illustrations);
            context.setCurrentStep("插画图片收集");
            return WorkflowContext.saveContext(context);
        });
    }
}
