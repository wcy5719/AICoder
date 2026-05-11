package com.wc.aicoder.ai.tools;

import cn.hutool.core.io.FileUtil;
import cn.hutool.json.JSONObject;
import com.wc.aicoder.ai.constant.AppConstant;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agent.tool.ToolMemoryId;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;

/**
 * 文件写入工具
 * 支持 AI 通过工具调用的方式写入文件
 */
@Slf4j
@Component
public class FileWriteTool extends BaseTool {

    @Autowired
    private ToolExecutionListener toolExecutionListener;

    @Tool("写入文件到指定路径")
    public String writeFile(
            @P("文件的相对路径")
            String relativeFilePath,
            @P("要写入文件的内容")
            String content,
            @ToolMemoryId String appId
    ) {
        log.info("[FileWriteTool] 开始执行 writeFile, appId={}, 文件={}", appId, relativeFilePath);
        
        // 记录工具执行开始
        if (toolExecutionListener != null) {
            toolExecutionListener.recordToolExecutionStart(appId, "writeFile", relativeFilePath);
        }
        
        try {
            Path path = Paths.get(relativeFilePath);
            if (!path.isAbsolute()) {
                // 相对路径处理，创建基于 appId 的项目目录
                Long appIdLong = null;
                if (appId != null) {
                    try {
                        appIdLong = Long.parseLong(appId);
                    } catch (NumberFormatException e) {
                        log.warn("[FileWriteTool] appId格式错误，使用当前时间戳: {}", e.getMessage());
                        appIdLong = System.currentTimeMillis();
                    }
                } else {
                    // 当 appId 为 null 时，使用当前时间戳，但记录警告
                    log.warn("[FileWriteTool] appId 为 null，使用当前时间戳创建目录");
                    appIdLong = System.currentTimeMillis();
                }
                // 尝试多种目录名格式（与 CodeGeneratorNode 保持一致）
                // 优先级：1. vue_project_{appId}  2. html_{appId}  3. multi_file_{appId}
                // 这样确保 Vue 项目生成时使用正确的目录
                String[] projectTypes = {"vue_project_", "html_", "multi_file_"};
                Path projectRoot = null;
                
                for (String type : projectTypes) {
                    String projectDirName = type + appIdLong;
                    Path potentialRoot = Paths.get(AppConstant.CODE_OUTPUT_ROOT_DIR, projectDirName);
                    if (Files.exists(potentialRoot) && Files.isDirectory(potentialRoot)) {
                        projectRoot = potentialRoot;
                        log.info("[FileWriteTool] 找到已存在的项目目录：{}", projectDirName);
                        break;
                    }
                }
                
                // 如果都没找到，使用默认的 vue_project_ 格式创建新目录
                if (projectRoot == null) {
                    String projectDirName = "vue_project_" + appIdLong;
                    projectRoot = Paths.get(AppConstant.CODE_OUTPUT_ROOT_DIR, projectDirName);
                    log.info("[FileWriteTool] 创建新的项目目录：{}", projectDirName);
                }
                
                path = projectRoot.resolve(relativeFilePath);
                log.info("[FileWriteTool] 文件将写入到：{}", path.toAbsolutePath());
            }
            // 创建父目录（如果不存在）
            Path parentDir = path.getParent();
            if (parentDir != null) {
                Files.createDirectories(parentDir);
                log.info("[FileWriteTool] 创建父目录: {}", parentDir);
            }
            // 写入文件内容
            Files.write(path, content.getBytes(),
                    StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING);
            
            // 记录工具执行成功
            if (toolExecutionListener != null) {
                toolExecutionListener.recordToolExecutionSuccess(appId, "writeFile", relativeFilePath);
            }
            
            log.info("[FileWriteTool] 成功写入文件: {}, 文件大小: {} bytes", 
                    path.toAbsolutePath(), Files.size(path));
            
            // 注意要返回相对路径，不能让 AI 把文件绝对路径返回给用户
            return "文件写入成功: " + relativeFilePath;
        } catch (IOException e) {
            String errorMessage = "文件写入失败: " + relativeFilePath + ", 错误: " + e.getMessage();
            log.error("[FileWriteTool] " + errorMessage, e);
            
            // 记录工具执行失败
            if (toolExecutionListener != null) {
                toolExecutionListener.recordToolExecutionFailure(appId, "writeFile", relativeFilePath, errorMessage);
            }
            
            return errorMessage;
        }
    }

    @Override
    public String getToolName() {
        return "writeFile";
    }

    @Override
    public String getDisplayName() {
        return "写入文件";
    }

    @Override
    public String generateToolExecutedResult(JSONObject arguments) {
        String relativeFilePath = arguments.getStr("relativeFilePath");
        String suffix = FileUtil.getSuffix(relativeFilePath);
        String content = arguments.getStr("content");
        return String.format("""
                        [工具调用] %s %s
                        ```%s
                        %s
                        ```
                        """, getDisplayName(), relativeFilePath, suffix, content);
    }
}
