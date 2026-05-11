package com.wc.aicoder.ai.tools;

import cn.hutool.json.JSONObject;
import com.wc.aicoder.ai.constant.AppConstant;
import dev.langchain4j.agent.tool.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;

/**
 * 文件修改工具
 * 支持 AI 通过工具调用的方式修改文件内容
 */
@Slf4j
@Component
public class FileModifyTool extends BaseTool {

    @Autowired
    private ToolExecutionListener toolExecutionListener;

    @Tool(value = "修改文件内容，用新内容替换指定的旧内容。如果未提供 oldContent，会自动读取文件并尝试匹配修改")
    public String modifyFile(
            @P("文件的相对路径")
            String relativeFilePath,
            @P(value = "要替换的旧内容（可选，如果不提供则自动查找匹配的内容）", required = false)
            String oldContent,
            @P("替换后的新内容")
            String newContent,
            @ToolMemoryId String appId
    ) {
        log.info("[FileModifyTool] 开始执行 modifyFile, appId={}, 文件={}, oldContent={}", 
                 appId, relativeFilePath, oldContent != null ? "已提供" : "未提供");
        
        // 记录工具执行开始
        if (toolExecutionListener != null) {
            toolExecutionListener.recordToolExecutionStart(appId, "modifyFile", relativeFilePath);
        }
        
        try {
            Path path = Paths.get(relativeFilePath);
            if (!path.isAbsolute()) {
                // 相对路径处理，基于 appId 的项目目录
                Long appIdLong = null;
                if (appId != null) {
                    try {
                        appIdLong = Long.parseLong(appId);
                    } catch (NumberFormatException e) {
                        log.warn("appId 格式错误，使用当前时间戳：{}", e.getMessage());
                        appIdLong = System.currentTimeMillis();
                    }
                } else {
                    // 当 appId 为 null 时，使用当前时间戳，但记录警告
                    log.warn("appId 为 null，使用当前时间戳创建目录");
                    appIdLong = System.currentTimeMillis();
                }
                String projectDirName = "vue_project_" + appIdLong;
                Path projectRoot = Paths.get(AppConstant.CODE_OUTPUT_ROOT_DIR, projectDirName);
                path = projectRoot.resolve(relativeFilePath);
            }
            if (!Files.exists(path) || !Files.isRegularFile(path)) {
                String errorMsg = "错误：文件不存在或不是文件 - " + relativeFilePath;
                log.error("[FileModifyTool] {}", errorMsg);
                
                // 记录工具执行失败
                if (toolExecutionListener != null) {
                    toolExecutionListener.recordToolExecutionFailure(appId, "modifyFile", relativeFilePath, errorMsg);
                }
                
                return errorMsg;
            }
            
            // 读取文件内容
            String originalContent = Files.readString(path);
            log.info("[FileModifyTool] 文件读取成功，内容长度：{} 字节", originalContent.length());
            
            String modifiedContent = null;
            
            // 如果提供了 oldContent，使用原来的逻辑
            if (oldContent != null && !oldContent.isEmpty()) {
                if (!originalContent.contains(oldContent)) {
                    String warnMsg = "警告：文件中未找到要替换的内容，文件未修改 - " + relativeFilePath;
                    log.warn("[FileModifyTool] {}", warnMsg);
                    log.warn("[FileModifyTool] 提供的 oldContent: {}", oldContent.substring(0, Math.min(100, oldContent.length())));
                    
                    // 记录工具执行失败（内容不匹配）
                    if (toolExecutionListener != null) {
                        toolExecutionListener.recordToolExecutionFailure(appId, "modifyFile", relativeFilePath, warnMsg);
                    }
                    
                    return warnMsg;
                }
                modifiedContent = originalContent.replace(oldContent, newContent);
            } else {
                // 未提供 oldContent，尝试智能匹配修改
                log.info("[FileModifyTool] 未提供 oldContent，尝试智能匹配修改");
                
                // 策略 1: 如果 newContent 包含在文件中，说明已经修改过了
                if (originalContent.contains(newContent)) {
                    String infoMsg = "信息：文件中已包含新内容，无需修改 - " + relativeFilePath;
                    log.info("[FileModifyTool] {}", infoMsg);
                    return infoMsg;
                }
                
                // 策略 2: 尝试从 newContent 推断要修改的内容
                // 例如：如果 newContent 是 "Hello, UK!"，尝试替换 "Hello, China!" 或 "Hello, World!"
                String[] commonPatterns = {
                    "Hello, World!",
                    "Hello, China!",
                    "Hello World",
                    "Hello China",
                    "hello world",
                    "hello china"
                };
                
                boolean modified = false;
                for (String pattern : commonPatterns) {
                    if (originalContent.contains(pattern)) {
                        log.info("[FileModifyTool] 找到匹配模式：{}", pattern);
                        modifiedContent = originalContent.replace(pattern, newContent);
                        modified = true;
                        break;
                    }
                }
                
                // 如果没有找到常见模式，尝试使用正则匹配
                if (!modified) {
                    // 尝试匹配 <h1>...</h1> 标签内容
                    java.util.regex.Pattern h1Pattern = java.util.regex.Pattern.compile("<h1[^>]*>([^<]*)</h1>");
                    java.util.regex.Matcher matcher = h1Pattern.matcher(originalContent);
                    if (matcher.find()) {
                        String currentH1 = matcher.group(1);
                        log.info("[FileModifyTool] 找到<h1>标签内容：{}", currentH1);
                        modifiedContent = originalContent.replace(currentH1, newContent);
                        modified = true;
                    }
                }
                
                // 如果还是没有找到，直接返回错误
                if (!modified) {
                    String errorMsg = "错误：无法自动匹配要修改的内容，请提供具体的 oldContent 参数";
                    log.error("[FileModifyTool] {}", errorMsg);
                    
                    if (toolExecutionListener != null) {
                        toolExecutionListener.recordToolExecutionFailure(appId, "modifyFile", relativeFilePath, errorMsg);
                    }
                    
                    return errorMsg;
                }
            }
            
            if (originalContent.equals(modifiedContent)) {
                String infoMsg = "信息：替换后文件内容未发生变化 - " + relativeFilePath;
                log.info("[FileModifyTool] {}", infoMsg);
                return infoMsg;
            }
            
            Files.writeString(path, modifiedContent, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            log.info("[FileModifyTool] 成功修改文件：{}", path.toAbsolutePath());
            
            // 记录工具执行成功
            if (toolExecutionListener != null) {
                toolExecutionListener.recordToolExecutionSuccess(appId, "modifyFile", relativeFilePath);
            }
            
            return "文件修改成功：" + relativeFilePath;
        } catch (IOException e) {
            String errorMessage = "修改文件失败：" + relativeFilePath + ", 错误：" + e.getMessage();
            log.error("[FileModifyTool] " + errorMessage, e);
            
            // 记录工具执行失败
            if (toolExecutionListener != null) {
                toolExecutionListener.recordToolExecutionFailure(appId, "modifyFile", relativeFilePath, errorMessage);
            }
            
            return errorMessage;
        }
    }

    @Override
    public String getToolName() {
        return "modifyFile";
    }

    @Override
    public String getDisplayName() {
        return "修改文件";
    }

    @Override
    public String generateToolExecutedResult(JSONObject arguments) {
        String relativeFilePath = arguments.getStr("relativeFilePath");
        String newContent = arguments.getStr("newContent");
        // 简化返回结果，只显示关键信息，避免复杂格式导致框架解析失败
        return String.format("[工具调用] %s %s", getDisplayName(), relativeFilePath);
    }
}
