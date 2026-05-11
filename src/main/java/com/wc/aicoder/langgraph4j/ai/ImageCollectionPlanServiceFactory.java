package com.wc.aicoder.langgraph4j.ai;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.UserMessage;
import jakarta.annotation.Resource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ImageCollectionPlanServiceFactory {//图片服务生成工厂：调用AI进行图片收集

    @Resource(name = "ollamaAiChatModel")
    private ChatModel ollamaAiChatModel;

    @Bean
    public ImageCollectionPlanService imageCollectionPlanService() {

        return AiServices.builder(ImageCollectionPlanService.class)
                .chatModel(ollamaAiChatModel)
                .build();
    }
}
