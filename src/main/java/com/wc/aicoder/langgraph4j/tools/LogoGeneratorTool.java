package com.wc.aicoder.langgraph4j.tools;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.RandomUtil;
import com.wc.aicoder.langgraph4j.model.ImageResource;
import com.wc.aicoder.langgraph4j.model.enums.ImageCategoryEnum;
import com.wc.aicoder.manager.MinioManager;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.MediaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Logo 图片生成工具
 */
@Slf4j
@Component
public class LogoGeneratorTool {

    @Autowired
    private MinioManager minioManager;

    @Tool("根据描述生成 Logo 设计图片，用于网站品牌标识")
    public List<ImageResource> generateLogos(@P("Logo 设计描述，如名称、行业、风格等，尽量详细") String description) {
        List<ImageResource> logoList = new ArrayList<>();
        try {
            // 构建 Logo 设计提示词
            String logoPrompt = String.format("生成一个专业的 Logo，Logo 中禁止包含任何文字！Logo 介绍：%s", description);
            
            // 直接调用Ollama API生成图片
            byte[] imageBytes = generateImageWithOllama(logoPrompt);
            
            if (imageBytes != null && imageBytes.length > 0) {
                // 保存图片到临时文件
                File tempFile = FileUtil.createTempFile("logo_", ".png", true);
                FileUtil.writeBytes(imageBytes, tempFile);
                
                // 尝试上传到MinIO
                String keyName = String.format("logo/%s/%s",
                        RandomUtil.randomString(5), tempFile.getName());
                String imageUrl = minioManager.uploadFile(keyName, tempFile);
                
                // 如果MinIO上传失败，保存到本地文件系统
                if (imageUrl == null) {
                    log.info("MinIO上传失败，尝试保存到本地文件系统");
                    try {
                        // 创建本地存储目录
                        File logoDir = new File("logo" + File.separator + RandomUtil.randomString(5));
                        if (!logoDir.exists()) {
                            logoDir.mkdirs();
                        }
                        
                        // 保存文件到本地目录
                        File localFile = new File(logoDir, tempFile.getName());
                        FileUtil.writeBytes(FileUtil.readBytes(tempFile), localFile);
                        
                        // 生成本地文件URL
                        imageUrl = "file://" + localFile.getAbsolutePath();
                        log.info("本地文件保存成功: {}", imageUrl);
                    } catch (Exception e) {
                        log.error("本地文件保存失败: {}", e.getMessage());
                    }
                }
                
                // 清理临时文件
                FileUtil.del(tempFile);
                
                if (imageUrl != null) {
                    logoList.add(ImageResource.builder()
                            .imageCategory(ImageCategoryEnum.LOGO)
                            .description(description)
                            .url(imageUrl)
                            .build());
                } else {
                    // 上传失败，返回默认Logo
                    addDefaultLogo(logoList, description);
                }
            } else {
                // 生成失败，返回默认Logo
                addDefaultLogo(logoList, description);
            }
        } catch (Exception e) {
            log.error("生成 Logo 失败: {}", e.getMessage(), e);
            // 异常处理，返回默认Logo
            addDefaultLogo(logoList, description);
        }
        return logoList;
    }
    
    /**
     * 直接调用 Ollama API 生成图片
     */
    private byte[] generateImageWithOllama(String prompt) throws Exception {
        int maxRetries = 3;
        int retryDelay = 2000; // 2 seconds
        
        for (int attempt = 1; attempt <= maxRetries; attempt++) {
            try {
                log.info("尝试生成 Logo (尝试 {} / {})...", attempt, maxRetries);
                
                // 创建 OkHttpClient，增加超时时间到 120 秒
                OkHttpClient httpClient = new OkHttpClient.Builder()
                        .connectTimeout(120, java.util.concurrent.TimeUnit.SECONDS)
                        .readTimeout(120, java.util.concurrent.TimeUnit.SECONDS)
                        .build();
                
                // 构建请求参数
                ObjectMapper objectMapper = new ObjectMapper();
                Map<String, Object> requestBody = Map.of(
                        "model", "x/z-image-turbo",
                        "prompt", prompt,
                        "stream", false,
                        "format", "base64"
                );
                
                // 发送请求到Ollama API
                Request request = new Request.Builder()
                        .url("http://localhost:11434/api/generate")
                        .post(RequestBody.create(MediaType.parse("application/json"), objectMapper.writeValueAsString(requestBody)))
                        .build();
                
                okhttp3.Response response = httpClient.newCall(request).execute();
                if (!response.isSuccessful()) {
                    String errorBody = response.body() != null ? response.body().string() : "No error body";
                    throw new IOException("Unexpected code " + response + ": " + errorBody);
                }
                
                // 解析响应
                String responseBody = response.body().string();
                log.info("Ollama API full response: {}", responseBody);
                
                JsonNode rootNode = objectMapper.readTree(responseBody);
                
                // 检查是否有image字段
                if (rootNode.has("image")) {
                    String imageBase64 = rootNode.get("image").asText();
                    log.info("Found image data in response, length: {}", imageBase64.length());
                    
                    // 移除data URL前缀
                    if (imageBase64.startsWith("data:image/")) {
                        int commaIndex = imageBase64.indexOf(",");
                        if (commaIndex > 0) {
                            imageBase64 = imageBase64.substring(commaIndex + 1);
                        }
                    }
                    
                    // 解码base64为字节数组
                    try {
                        byte[] imageBytes = java.util.Base64.getDecoder().decode(imageBase64);
                        log.info("Successfully decoded image, size: {} bytes", imageBytes.length);
                        return imageBytes;
                    } catch (Exception e) {
                        log.error("Failed to decode base64 image: {}", e.getMessage());
                    }
                }
                
                // 检查是否有response字段
                if (rootNode.has("response")) {
                    String generatedContent = rootNode.get("response").asText();
                    log.info("Ollama API response: {}", generatedContent);
                    
                    // 尝试从response字段中提取base64图像
                    if (generatedContent.contains("data:image/")) {
                        log.info("Found image data in response text");
                        int startIndex = generatedContent.indexOf("data:image/");
                        int endIndex = generatedContent.indexOf("\n", startIndex);
                        if (endIndex == -1) {
                            endIndex = generatedContent.length();
                        }
                        String imageBase64 = generatedContent.substring(startIndex, endIndex);
                        
                        // 移除data URL前缀
                        if (imageBase64.startsWith("data:image/")) {
                            int commaIndex = imageBase64.indexOf(",");
                            if (commaIndex > 0) {
                                imageBase64 = imageBase64.substring(commaIndex + 1);
                            }
                        }
                        
                        // 解码base64为字节数组
                        try {
                            byte[] imageBytes = java.util.Base64.getDecoder().decode(imageBase64);
                            log.info("Successfully decoded image from response text, size: {} bytes", imageBytes.length);
                            return imageBytes;
                        } catch (Exception e) {
                            log.error("Failed to decode base64 image from response text: {}", e.getMessage());
                        }
                    }
                }
                
                // 没有找到图像数据，返回null
                log.info("No image data found in response");
                return null;
            } catch (Exception e) {
                log.warn("Logo生成尝试失败 ({}): {}", attempt, e.getMessage());
                if (attempt < maxRetries) {
                    log.info("{}秒后重试...", retryDelay / 1000);
                    Thread.sleep(retryDelay);
                    retryDelay *= 2; // 指数退避
                } else {
                    throw e;
                }
            }
        }
        return null;
    }
    
    /**
     * 添加默认Logo
     */
    private void addDefaultLogo(List<ImageResource> logoList, String description) {
        String defaultLogoUrl = "https://via.placeholder.com/512x512?text=Logo+Generated";
        logoList.add(ImageResource.builder()
                .imageCategory(ImageCategoryEnum.LOGO)
                .description(description)
                .url(defaultLogoUrl)
                .build());
    }
}