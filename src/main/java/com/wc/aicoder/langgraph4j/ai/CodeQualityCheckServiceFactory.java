package com.wc.aicoder.langgraph4j.ai;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.service.AiServices;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Bean;

@Slf4j
@Configuration
public class CodeQualityCheckServiceFactory {

    // 使用 glm-4.7-flash:latest 进行质量检查（最新模型，性能更好）
    @Resource(name = "ollamaAiChatModel")
    private ChatModel chatModel;

    @Bean
    public CodeQualityCheckService codeQualityCheckService(){
        log.info("代码质量检查使用模型：glm-4.7-flash:latest (最新模型，性能更好)");
        return AiServices.builder(CodeQualityCheckService.class)
                .chatModel(chatModel)
                .build();
    }
}
