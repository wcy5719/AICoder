package com.wc.aicoder.config;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.ollama.OllamaChatModel;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Scope;

import java.time.Duration;

@Configuration
@ConfigurationProperties(prefix = "langchain4j.ollama.routing-chat-model")
public class RoutingAiModelConfig {

    private String baseUrl;

    private String modelName;

    private Double temperature;

    private Long timeout;

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getModelName() {
        return modelName;
    }

    public void setModelName(String modelName) {
        this.modelName = modelName;
    }

    public Double getTemperature() {
        return temperature;
    }

    public void setTemperature(Double temperature) {
        this.temperature = temperature;
    }

    public Long getTimeout() {
        return timeout;
    }

    public void setTimeout(Long timeout) {
        this.timeout = timeout;
    }

    @Bean(name = {"routingChatModelPrototype", "routingChatModel"})
    @Scope("prototype")
    public ChatModel routingChatModelPrototype(){
        if (temperature != null) {
            return OllamaChatModel.builder()
                    .modelName(modelName)
                    .baseUrl(baseUrl)
                    .temperature(temperature)
                    .timeout(Duration.ofMillis(timeout))
                    .build();
        } else {
            return OllamaChatModel.builder()
                    .modelName(modelName)
                    .baseUrl(baseUrl)
                    .timeout(Duration.ofMillis(timeout))
                    .build();
        }
    }
}
