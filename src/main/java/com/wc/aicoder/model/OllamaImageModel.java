package com.wc.aicoder.model;

import dev.langchain4j.data.image.Image;
import dev.langchain4j.model.image.ImageModel;
import dev.langchain4j.model.output.Response;
import lombok.Builder;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;

/**
 * Ollama Image Model implementation.
 * <p>
 * This implementation calls Ollama's /api/generate endpoint to generate images.
 * Note: Currently Ollama does not natively support text-to-image generation.
 * This implementation is designed to work with future Ollama image generation models
 * or custom models that support image generation via the generate endpoint.
 * <p>
 * When Ollama adds native image generation support, this implementation can be updated
 * to parse the base64-encoded image data from the response.
 *
 * @see <a href="https://github.com/ollama/ollama/blob/main/docs/api.md">Ollama API Documentation</a>
 */
public class OllamaImageModel implements ImageModel {

    private static final Logger log = LoggerFactory.getLogger(OllamaImageModel.class);

    private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");
    private static final String DEFAULT_BASE_URL = "http://localhost:11434";
    private static final String GENERATE_ENDPOINT = "/api/generate";
    private static final Duration DEFAULT_TIMEOUT = Duration.ofMinutes(5);

    private final String baseUrl;
    private final String modelName;
    private final Duration timeout;
    private final OkHttpClient httpClient;
    private final ObjectMapper objectMapper;

    @Builder
    private OllamaImageModel(String baseUrl, String modelName, Duration timeout) {
        this.baseUrl = baseUrl != null ? baseUrl : DEFAULT_BASE_URL;
        this.modelName = modelName;
        this.timeout = timeout != null ? timeout : DEFAULT_TIMEOUT;
        this.objectMapper = new ObjectMapper();
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(this.timeout)
                .readTimeout(this.timeout)
                .writeTimeout(this.timeout)
                .build();
    }

    @Override
    public Response<Image> generate(String prompt) {
        try {
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", modelName);
            requestBody.put("prompt", prompt);
            requestBody.put("stream", false);

            String jsonBody = objectMapper.writeValueAsString(requestBody);

            Request request = new Request.Builder()
                    .url(baseUrl + GENERATE_ENDPOINT)
                    .post(RequestBody.create(jsonBody, JSON))
                    .build();

            try (okhttp3.Response response = httpClient.newCall(request).execute()) {
                if (!response.isSuccessful()) {
                    String errorBody = response.body() != null ? response.body().string() : "null";
                    throw new IOException("Ollama API error: " + response.code() + " - " + errorBody);
                }

                String responseBody = response.body().string();
                JsonNode rootNode = objectMapper.readTree(responseBody);

                // Ollama's generate endpoint returns:
                // { "model": "...", "response": "...", "done": true, ... }
                // When image generation is supported, the response will likely contain
                // base64-encoded image data in a specific field.
                
                String generatedContent = rootNode.path("response").asText();
                log.debug("Ollama generate response: {}", generatedContent);

                // TODO: Update this logic when Ollama adds native image generation support.
                // Expected future response format might include:
                // { "model": "...", "image": "base64-data", "done": true, ... }
                // or
                // { "model": "...", "images": ["base64-data"], "done": true, ... }
                
                // For now, return null as Ollama does not support image generation.
                // When support is added, parse the base64 image data and create an Image object:
                // Image image = Image.builder()
                //         .base64Data(base64ImageData)
                //         .mimeType("image/png")
                //         .build();
                // return Response.from(image);
                
                return Response.from(null);
            }
        } catch (Exception e) {
            log.error("Failed to generate image with Ollama model '{}': {}", modelName, e.getMessage(), e);
            return Response.from(null);
        }
    }

    public static OllamaImageModelBuilder builder() {
        return new OllamaImageModelBuilder();
    }

    /**
     * Builder for OllamaImageModel.
     */
    public static class OllamaImageModelBuilder {
        private String baseUrl;
        private String modelName;
        private Duration timeout;

        public OllamaImageModelBuilder baseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
            return this;
        }

        public OllamaImageModelBuilder modelName(String modelName) {
            this.modelName = modelName;
            return this;
        }

        public OllamaImageModelBuilder timeout(Duration timeout) {
            this.timeout = timeout;
            return this;
        }

        public OllamaImageModelBuilder timeout(java.time.temporal.TemporalAmount timeout) {
            this.timeout = Duration.from(timeout);
            return this;
        }

        public OllamaImageModel build() {
            return new OllamaImageModel(baseUrl, modelName, timeout);
        }
    }
}
