package com.wc.aicoder.core;

import com.wc.aicoder.ai.aiservice.AiCodeGeneratorService;
import com.wc.aicoder.ai.aiservice.AiCodeGeneratorServiceFactory;
import com.wc.aicoder.ai.tools.ToolExecutionListener;
import com.wc.aicoder.model.enums.CodeGenTypeEnum;
import dev.langchain4j.agent.tool.ToolExecutionRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.File;
import java.util.*;

@Slf4j
@Component
public class VueProjectCodeGenerator {

    @Autowired
    private AiCodeGeneratorServiceFactory aiCodeGeneratorServiceFactory;

    @Autowired
    private ToolExecutionListener toolExecutionListener;

    @Autowired
    private com.wc.aicoder.ai.tools.FileWriteTool fileWriteTool;
    
    // 用于存储当前生成的项目目录，让 FileWriteTool 可以使用
    private static final ThreadLocal<String> currentProjectDir = new ThreadLocal<>();

    public Set<String> generateVueProject(String appId, String userMessage, String projectDir, String userRequirement) {
        log.info("[VueProjectCodeGenerator] 开始生成 Vue 项目，appId: {}, 项目目录：{}", appId, projectDir);
        log.info("[VueProjectCodeGenerator] 用户原始需求：{}", userRequirement);
        
        // 设置当前项目目录，让 FileWriteTool 可以使用
        currentProjectDir.set(projectDir);
        log.info("[VueProjectCodeGenerator] 已设置当前项目目录：{}", projectDir);

        try {
            runGenerationRound(appId, userMessage, 1);
            Set<String> generatedFiles = toolExecutionListener.getGeneratedFiles(appId);
            log.info("[VueProjectCodeGenerator] 生成的文件列表：{}", generatedFiles);
            return generatedFiles;
        } catch (Exception e) {
            log.error("[VueProjectCodeGenerator] 生成 Vue 项目失败：{}", e.getMessage(), e);
            throw new RuntimeException("Vue 项目生成失败：" + e.getMessage(), e);
        } finally {
            // 清理 ThreadLocal，避免内存泄漏
            currentProjectDir.remove();
            log.info("[VueProjectCodeGenerator] 已清理 ThreadLocal");
        }
    }

    private void runGenerationRound(String appId, String prompt, int round) {
        log.info("[VueProjectCodeGenerator] 开始第 {} 轮代码生成", round);
        long startTime = System.currentTimeMillis();

        AiCodeGeneratorService aiService = aiCodeGeneratorServiceFactory.createAiCodeGeneratorService(appId, CodeGenTypeEnum.VUE_PROJECT);
        log.info("[VueProjectCodeGenerator] 开始调用 AI 服务生成代码...");

        ChatResponse response = aiService.generateVueProjectCode(appId, prompt);
        long endTime = System.currentTimeMillis();
        log.info("[VueProjectCodeGenerator] AI 调用完成，耗时：{} ms", endTime - startTime);

        boolean foundToolRequests = false;
        if (response.aiMessage() != null && response.aiMessage().hasToolExecutionRequests()) {
            log.info("[VueProjectCodeGenerator] 找到工具执行请求（标准格式）");
            foundToolRequests = true;
            executeToolRequests(response.aiMessage().toolExecutionRequests(), appId);
        }

        if (!foundToolRequests && response.aiMessage() != null) {
            // 尝试从 text 字段解析（AI 将工具调用放在 text 字段中）
            String text = response.aiMessage().text();
            if (text != null && !text.isEmpty()) {
                log.info("[VueProjectCodeGenerator] 从 text 字段解析工具调用请求，text 长度：{} 字符", text.length());
                foundToolRequests = parseToolRequestsFromText(text, appId);
            }
            
            // 如果 text 为空，尝试从 thinking 字段解析
            if (!foundToolRequests) {
                String thinking = response.aiMessage().thinking();
                if (thinking != null && !thinking.isEmpty()) {
                    log.info("[VueProjectCodeGenerator] 从 thinking 字段解析工具调用请求，thinking 长度：{} 字符", thinking.length());
                    foundToolRequests = parseToolRequestsFromText(thinking, appId);
                }
            }
        }

        if (!foundToolRequests) {
            log.warn("[VueProjectCodeGenerator] 未找到工具调用请求");
        }

        waitForToolConvergence(appId, 90);
        if (toolExecutionListener != null) {
            log.info("[VueProjectCodeGenerator] 第 {} 轮工具统计：{}", round, toolExecutionListener.getGenerationStats(appId));
            log.info("[VueProjectCodeGenerator] 第 {} 轮已生成文件：{}", round, toolExecutionListener.getGeneratedFiles(appId));
        }
    }

    private void executeToolRequests(List<ToolExecutionRequest> toolRequests, String appId) {
        for (ToolExecutionRequest toolRequest : toolRequests) {
            log.info("[VueProjectCodeGenerator] 执行工具请求：{}, 参数：{}", toolRequest.name(), toolRequest.arguments());
            
            if ("writeFile".equals(toolRequest.name())) {
                try {
                    cn.hutool.json.JSONObject arguments = cn.hutool.json.JSONUtil.parseObj(toolRequest.arguments());
                    String relativeFilePath = arguments.getStr("relativeFilePath");
                    String content = arguments.getStr("content");
                    if (relativeFilePath != null && content != null) {
                        log.info("[VueProjectCodeGenerator] 执行 writeFile 工具：{}, 内容长度：{} 字符", relativeFilePath, content.length());
                        fileWriteTool.writeFile(relativeFilePath, content, appId);
                        log.info("[VueProjectCodeGenerator] writeFile 工具执行成功");
                    }
                } catch (Exception e) {
                    log.error("[VueProjectCodeGenerator] writeFile 工具执行失败：{}", e.getMessage(), e);
                }
            }
        }
    }

    private void waitForToolConvergence(String appId, int timeoutSeconds) {
        log.info("[VueProjectCodeGenerator] 等待工具调用收敛，最多 {} 秒", timeoutSeconds);
        long startWaitAt = System.currentTimeMillis();
        
        int lastFileCount = 0;
        int stableCount = 0; // 文件数量稳定的次数
        int stableThreshold = 3; // 连续 3 次检查文件数量不变，认为收敛
        
        while ((System.currentTimeMillis() - startWaitAt) < timeoutSeconds * 1000L) {
            try {
                Thread.sleep(1000); // 每秒检查一次
                
                // 检查文件生成数量是否稳定
                if (toolExecutionListener != null) {
                    Set<String> generatedFiles = toolExecutionListener.getGeneratedFiles(appId);
                    int currentFileCount = generatedFiles.size();
                    
                    if (currentFileCount > 0 && currentFileCount == lastFileCount) {
                        stableCount++;
                        log.debug("[VueProjectCodeGenerator] 文件数量稳定计数：{}/{}", stableCount, stableThreshold);
                    } else if (currentFileCount > lastFileCount) {
                        // 有新文件生成，重置稳定计数
                        log.info("[VueProjectCodeGenerator] 发现新文件，当前文件数：{}", currentFileCount);
                        stableCount = 0;
                        lastFileCount = currentFileCount;
                    }
                    
                    // 如果文件数量已经稳定，提前结束等待
                    if (stableCount >= stableThreshold) {
                        log.info("[VueProjectCodeGenerator] 工具调用已收敛，文件数量稳定在 {} 个，提前结束等待", currentFileCount);
                        break;
                    }
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }

        // 最终统计
        if (toolExecutionListener != null) {
            Set<String> finalFiles = toolExecutionListener.getGeneratedFiles(appId);
            log.info("[VueProjectCodeGenerator] 工具调用收敛等待完成，最终生成 {} 个文件：{}", finalFiles.size(), finalFiles);
        } else {
            log.info("[VueProjectCodeGenerator] 工具调用收敛等待完成");
        }
    }

    public boolean validateProject(String projectDir) {
        log.info("[VueProjectCodeGenerator] 验证项目完整性，目录：{}", projectDir);

        // 只检查最核心的文件，其他文件根据项目需求可选
        List<String> coreRequiredFiles = Arrays.asList(
                "package.json",
                "index.html",
                "src/App.vue"
        );

        boolean isComplete = true;
        for (String fileName : coreRequiredFiles) {
            File file = new File(projectDir, fileName);
            if (!file.exists()) {
                log.error("[VueProjectCodeGenerator] 缺失核心文件：{}", fileName);
                isComplete = false;
            } else {
                log.info("[VueProjectCodeGenerator] 核心文件存在：{} ({} bytes)", fileName, file.length());
            }
        }

        // 检查是否至少生成了一个 Vue 组件文件
        File srcDir = new File(projectDir, "src");
        if (srcDir.exists() && srcDir.isDirectory()) {
            try {
                long vueFileCount = java.nio.file.Files.walk(srcDir.toPath())
                        .filter(path -> path.toString().endsWith(".vue"))
                        .count();
                if (vueFileCount > 0) {
                    log.info("[VueProjectCodeGenerator] 找到 {} 个 Vue 组件文件", vueFileCount);
                } else {
                    log.error("[VueProjectCodeGenerator] 未找到任何 Vue 组件文件");
                    isComplete = false;
                }
            } catch (Exception e) {
                log.error("[VueProjectCodeGenerator] 扫描 Vue 文件失败：{}", e.getMessage(), e);
                isComplete = false;
            }
        } else {
            log.error("[VueProjectCodeGenerator] src 目录不存在");
            isComplete = false;
        }

        return isComplete;
    }
    
    /**
     * 从文本中提取并解析工具调用请求
     * @param text 包含 JSON 的文本
     * @param appId 应用 ID
     * @return 是否找到工具调用请求
     */
    private boolean parseToolRequestsFromText(String text, String appId) {
        try {
            log.info("[VueProjectCodeGenerator] 开始从文本中提取 JSON，文本长度：{} 字符", text.length());
            
            // 使用正则表达式提取 JSON 对象
            // 匹配 { ... } 结构，支持嵌套
            String jsonContent = extractJsonFromText(text);
            if (jsonContent == null || jsonContent.isEmpty()) {
                log.warn("[VueProjectCodeGenerator] 未能从文本中提取 JSON 内容");
                return false;
            }
            
            log.info("[VueProjectCodeGenerator] 提取到 JSON 内容，长度：{} 字符", jsonContent.length());
            
            // 尝试解析提取的 JSON
            cn.hutool.json.JSONObject json = null;
            try {
                json = cn.hutool.json.JSONUtil.parseObj(jsonContent);
            } catch (cn.hutool.json.JSONException e) {
                log.warn("[VueProjectCodeGenerator] JSON 解析失败，尝试修复后重新解析：{}", e.getMessage());
                // 尝试修复 JSON
                String fixedJson = fixMalformedJson(jsonContent);
                try {
                    json = cn.hutool.json.JSONUtil.parseObj(fixedJson);
                    log.info("[VueProjectCodeGenerator] JSON 修复后解析成功！");
                } catch (cn.hutool.json.JSONException e2) {
                    log.error("[VueProjectCodeGenerator] JSON 修复后仍然解析失败：{}", e2.getMessage());
                    // 记录修复后的 JSON 以便调试
                    log.error("[VueProjectCodeGenerator] 修复后的 JSON 前 500 字符：{}", fixedJson.substring(0, Math.min(500, fixedJson.length())));
                    throw e; // 抛出原始异常
                }
            }
            
            // 从 aiMessage 对象中获取 toolExecutionRequests
            cn.hutool.json.JSONObject aiMessage = json.getJSONObject("aiMessage");
            if (aiMessage == null) {
                log.warn("[VueProjectCodeGenerator] JSON 中没有找到 aiMessage 对象");
                return false;
            }
            
            cn.hutool.json.JSONArray toolRequests = aiMessage.getJSONArray("toolExecutionRequests");
            if (toolRequests != null && !toolRequests.isEmpty()) {
                log.info("[VueProjectCodeGenerator] 从 aiMessage 中找到 {} 个工具调用请求", toolRequests.size());
                
                for (int i = 0; i < toolRequests.size(); i++) {
                    try {
                        cn.hutool.json.JSONObject toolRequest = toolRequests.getJSONObject(i);
                        String name = toolRequest.getStr("name");
                        cn.hutool.json.JSONObject arguments = toolRequest.getJSONObject("arguments");
                        
                        if ("writeFile".equals(name)) {
                            String relativeFilePath = arguments.getStr("relativeFilePath");
                            String content = arguments.getStr("content");
                            if (relativeFilePath != null && content != null) {
                                log.info("[VueProjectCodeGenerator] 执行 writeFile 工具：{}, 内容长度：{} 字符", relativeFilePath, content.length());
                                String result = fileWriteTool.writeFile(relativeFilePath, content, appId);
                                log.info("[VueProjectCodeGenerator] writeFile 工具执行结果：{}", result);
                            }
                        }
                    } catch (Exception e) {
                        log.error("[VueProjectCodeGenerator] 解析第 {} 个工具调用请求失败：{}", i, e.getMessage());
                        // 继续处理下一个工具调用
                    }
                }
                
                return true;
            } else {
                log.warn("[VueProjectCodeGenerator] aiMessage 中没有找到 toolExecutionRequests");
                return false;
            }
        } catch (Exception e) {
            log.error("[VueProjectCodeGenerator] 从文本中解析工具调用请求失败：{}", e.getMessage(), e);
            log.error("[VueProjectCodeGenerator] 原始文本前 500 字符：{}", text.substring(0, Math.min(500, text.length())));
            return false;
        }
    }
    
    /**
     * 从文本中提取 JSON 对象
     * @param text 包含 JSON 的文本
     * @return 提取的 JSON 字符串
     */
    private String extractJsonFromText(String text) {
        // 找到第一个 { 的位置
        int start = text.indexOf('{');
        if (start < 0) {
            return null;
        }
        
        // 计算括号匹配，找到对应的 }
        // 需要区分字符串中的 { } 和 JSON 结构的 { }
        int braceCount = 0;
        int end = -1;
        boolean inString = false;
        boolean escaped = false;
        
        for (int i = start; i < text.length(); i++) {
            char c = text.charAt(i);
            
            if (escaped) {
                escaped = false;
                continue;
            }
            
            if (c == '\\') {
                escaped = true;
                continue;
            }
            
            if (c == '"' && !escaped) {
                inString = !inString;
                continue;
            }
            
            // 只在不在字符串中时才计算括号
            if (!inString) {
                if (c == '{') {
                    braceCount++;
                } else if (c == '}') {
                    braceCount--;
                    if (braceCount == 0) {
                        end = i;
                        break;
                    }
                }
            }
        }
        
        if (end < 0) {
            log.warn("[VueProjectCodeGenerator] JSON 括号不匹配，无法提取完整 JSON");
            // 尝试使用简单方法：找到最后一个 }
            int lastBrace = text.lastIndexOf('}');
            if (lastBrace > start) {
                log.info("[VueProjectCodeGenerator] 使用备用方案：提取从 {} 到 {} 的 JSON", start, lastBrace);
                return text.substring(start, lastBrace + 1);
            }
            return null;
        }
        
        String extracted = text.substring(start, end + 1);
        log.info("[VueProjectCodeGenerator] 成功提取 JSON，长度：{} 字符", extracted.length());
        return extracted;
    }
    
    /**
     * 修复常见的 JSON 格式错误
     * @param json 可能有错误的 JSON 字符串
     * @return 修复后的 JSON 字符串
     */
    private String fixMalformedJson(String json) {
        if (json == null || json.isEmpty()) {
            return json;
        }
        
        String fixed = json;
        
        // 1. 移除末尾的逗号（在 } 或 ] 之前）
        fixed = fixed.replaceAll(",\\s*}", "}");
        fixed = fixed.replaceAll(",\\s*]", "]");
        
        // 2. 移除开头的多余字符（保留第一个 {）
        int firstBrace = fixed.indexOf('{');
        if (firstBrace > 0) {
            fixed = fixed.substring(firstBrace);
        }
        
        // 3. 确保以 } 结尾
        int lastBrace = fixed.lastIndexOf('}');
        if (lastBrace >= 0 && lastBrace < fixed.length() - 1) {
            fixed = fixed.substring(0, lastBrace + 1);
        }
        
        // 4. 修复未转义的双引号（在字符串值中）
        // 这个比较复杂，暂时不做
        
        // 5. 移除控制字符（除了换行和制表符）
        fixed = fixed.replaceAll("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F]", "");
        
        if (!fixed.equals(json)) {
            log.info("[VueProjectCodeGenerator] JSON 修复完成，原始长度：{}, 修复后长度：{}", json.length(), fixed.length());
        }
        
        return fixed;
    }
}