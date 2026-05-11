package com.wc.aicoder.config;

import com.wc.aicoder.model.OllamaImageModel;
import dev.langchain4j.model.image.ImageModel;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
@ConfigurationProperties(prefix = "langchain4j.ollama.image-model")
@Data
public class ImageModelConfig {

    private String baseUrl;

    private String modelName;

    private Long timeout;

    @Bean
    public ImageModel imageModel() {
        return OllamaImageModel.builder()
                .baseUrl(baseUrl)
                .modelName(modelName)
                .timeout(Duration.ofMillis(timeout))
                .build();
    }

}
