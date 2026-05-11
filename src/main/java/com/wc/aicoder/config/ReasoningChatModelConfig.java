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
@ConfigurationProperties(prefix = "langchain4j.ollama.reasoning-streaming-chat-model")
@Data
public class ReasoningChatModelConfig {

    private String baseUrl;

    private String apiKey;

    private String modelName;

    private Integer maxTokens;

    private Double temperature;

    private Boolean logRequests = false;

    private Boolean logResponses = false;

    private Long timeout;

    @Bean(name = {"reasoningChatModelPrototype", "reasoningChatModel"})
    @Scope("prototype")
    public ChatModel reasoningChatModelPrototype(){

        return OllamaChatModel.builder()
                .baseUrl(baseUrl)
                .temperature(temperature)
                .modelName(modelName)
                .logRequests(logRequests)
                .logResponses(logResponses)
                .timeout(Duration.ofMillis(timeout))
                .build();

    }
}
