package com.wc.aicoder.config;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.ollama.OllamaChatModel;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Scope;

import java.time.Duration;

@Configuration
@ConfigurationProperties(prefix = "langchain4j.ollama.chat-model")
@Data
public class ChatModelConfig {

    private String baseUrl;

    private Double temperature;

    private String modelName;

    private Long timeout;

    @Bean(name = {"chatModelPrototype", "ollamaAiChatModel"})
    @Scope("prototype")
    public ChatModel chatModelPrototype(){

        return OllamaChatModel.builder()
                .baseUrl(baseUrl)
                .temperature(temperature)
                .modelName(modelName)
                .timeout(Duration.ofMillis(timeout))
                .build();
    }

}