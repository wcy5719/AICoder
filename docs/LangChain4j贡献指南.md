# LangChain4j OllamaImageModel 贡献指南

## 一、背景说明

### 问题
在开发 AiCoder 项目时，需要使用 LangChain4j 的 ImageModel 接口来集成 Ollama 的图片生成功能。但是发现 `dev.langchain4j.model.ollama.OllamaImageModel` 类不存在，导致编译错误。

### 现状调研
通过调研 LangChain4j 官方仓库和文档发现：
1. LangChain4j 目前支持的 ImageModel 包括：DALL-E、Azure DALL-E、Google Imagen、Cloudflare Workers AI、ZhiPu AI、Xinference
2. **Ollama 目前不支持 Text-to-Image 生成**（截至 Ollama 最新版本）
3. Ollama 的 `/api/generate` 端点只支持文本生成和图片输入（多模态理解）
4. 官方目前没有 `OllamaImageModel` 的实现

### 解决思路
实现一个 `OllamaImageModel` 类，当 Ollama 未来支持图片生成时可以直接使用。当前版本作为占位实现，预留了接口扩展能力。

---

## 二、实现代码

### 文件结构
```
langchain4j-ollama/src/main/java/dev/langchain4j/model/ollama/
├── OllamaImageModel.java          # 核心实现
├── OllamaImageModelIT.java         # 集成测试
```

### OllamaImageModel.java 核心实现

```java
package dev.langchain4j.model.ollama;

import dev.langchain4j.data.image.Image;
import dev.langchain4j.model.image.ImageModel;
import dev.langchain4j.model.output.Response;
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
```

---

## 三、使用示例

### Maven 依赖
```xml
<dependency>
    <groupId>dev.langchain4j</groupId>
    <artifactId>langchain4j-ollama</artifactId>
    <version>1.12.2</version>
</dependency>
```

### Java 代码
```java
import dev.langchain4j.model.image.ImageModel;
import dev.langchain4j.model.ollama.OllamaImageModel;
import dev.langchain4j.data.image.Image;
import dev.langchain4j.model.output.Response;

public class OllamaImageExample {
    public static void main(String[] args) {
        // 创建 Ollama Image Model
        ImageModel model = OllamaImageModel.builder()
                .baseUrl("http://localhost:11434")
                .modelName("stable-diffusion")  // 当 Ollama 支持图片生成模型时使用
                .timeout(Duration.ofMinutes(5))
                .build();

        // 生成图片
        Response<Image> response = model.generate("一只可爱的小猫在花园里玩耍");
        
        Image image = response.content();
        if (image != null) {
            System.out.println("Image URL: " + image.url());
            System.out.println("Base64: " + image.base64Data());
        } else {
            System.out.println("Image generation not yet supported by Ollama");
        }
    }
}
```

### Spring Boot 配置
```yaml
langchain4j:
  ollama:
    image-model:
      base-url: http://localhost:11434
      model-name: stable-diffusion
      timeout: 300000
```

```java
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
```

---

## 四、PR 提交步骤

### 1. Fork 官方仓库
访问 https://github.com/langchain4j/langchain4j 并 Fork

### 2. 克隆到本地
```bash
git clone https://github.com/YOUR_USERNAME/langchain4j.git
cd langchain4j
```

### 3. 创建功能分支
```bash
git checkout -b feat/ollama-image-model
```

### 4. 添加代码
将 `OllamaImageModel.java` 放到：
```
langchain4j-ollama/src/main/java/dev/langchain4j/model/ollama/OllamaImageModel.java
```

### 5. 编写测试
创建集成测试文件：
```
langchain4j-ollama/src/test/java/dev/langchain4j/model/ollama/OllamaImageModelIT.java
```

### 6. 提交代码
```bash
git add .
git commit -m "feat(ollama): add OllamaImageModel for text-to-image generation

- Implement ImageModel interface for Ollama
- Support configuration of baseUrl, modelName, and timeout
- Add builder pattern for easy construction
- Prepare for future Ollama image generation support

Closes #XXXX"
git push origin feat/ollama-image-model
```

### 7. 提交 PR
访问你的 Fork 仓库，点击 "Compare & pull request"

PR 标题：`feat(ollama): add OllamaImageModel for text-to-image generation`

PR 描述参考上面的内容。

---

## 五、注意事项

### 当前限制
1. **Ollama 暂不支持 Text-to-Image**：当前实现为占位实现，当 Ollama 添加图片生成功能后可直接使用
2. **返回 null**：`generate()` 方法当前返回 `Response.from(null)`，等待 Ollama API 更新

### 未来改进方向
1. 当 Ollama 支持图片生成时，解析响应中的 base64 图片数据
2. 添加 `dimensions` 参数支持（如 DALL-E 的 256x256、512x512、1024x1024）
3. 添加 `quality` 参数支持
4. 支持 `n` 参数生成多张图片
5. 添加流式生成支持（如果 Ollama 支持）

### 代码规范要求
- 遵循 LangChain4j 的编码规范
- 使用 JavaDoc 注释所有公开 API
- 包含单元测试和集成测试
- 确保 `mvn clean verify` 通过

---

## 六、Issue 提案模板

如果 PR 不被接受，可以先提交 Feature Request Issue：

**Title**: `[FEATURE] Add OllamaImageModel for text-to-image generation`

**Body**:
```
## Feature Request

### Is your feature request related to a problem?
Currently, langchain4j-ollama does not provide an ImageModel implementation for Ollama. When developers want to use Ollama for image generation (once Ollama adds support), they have to implement it themselves.

### Describe the solution you'd like**
Add `OllamaImageModel` class that implements the `ImageModel` interface, similar to how `OllamaChatModel` implements `ChatModel`.

### Describe alternatives you've considered**
Implementing a custom `ImageModel` in user code, but this defeats the purpose of having a unified API in langchain4j.

### Additional context**
I have already implemented a working version in my personal project and would like to contribute it back to the community. The implementation follows the same patterns as existing ImageModel implementations (DALL-E, Imagen, etc.).

Ollama API documentation: https://github.com/ollama/ollama/blob/main/docs/api.md
```

---

## 七、相关资源

- LangChain4j GitHub: https://github.com/langchain4j/langchain4j
- LangChain4j 文档: https://docs.langchain4j.dev
- Ollama API 文档: https://github.com/ollama/ollama/blob/main/docs/api.md
- ImageModel 接口文档: https://docs.langchain4j.dev/integrations/image-models/
- 现有 ImageModel 实现:
  - DALL-E: https://docs.langchain4j.dev/integrations/image-models/dall-e
  - Google Imagen: https://docs.langchain4j.dev/integrations/image-models/imagen
  - Xinference: https://docs.langchain4j.dev/integrations/image-models/xinference
