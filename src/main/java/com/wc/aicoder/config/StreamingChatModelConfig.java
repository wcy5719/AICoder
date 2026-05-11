package com.wc.aicoder.config;

import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.ollama.OllamaStreamingChatModel;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Scope;

import java.time.Duration;

@Configuration
@ConfigurationProperties(prefix = "langchain4j.ollama.streaming-chat-model")
@Data
public class StreamingChatModelConfig {

    private String baseUrl;

    private Double temperature;

    private String modelName;

    private Long timeout;

    @Bean
    @Scope("prototype")
    public StreamingChatModel streamingChatModelPrototype(){

        return OllamaStreamingChatModel.builder()
                .baseUrl(baseUrl)
                .temperature(temperature)
                .modelName(modelName)
                .timeout(Duration.ofMillis(timeout))
                .build();
    }

}
