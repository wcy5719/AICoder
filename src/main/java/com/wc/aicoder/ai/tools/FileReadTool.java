package com.wc.aicoder.ai.tools;

import cn.hutool.json.JSONObject;
import com.wc.aicoder.ai.constant.AppConstant;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agent.tool.ToolMemoryId;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;


/**
 * 文件读取工具
 * 支持 AI 通过工具调用的方式读取文件内容
 */
@Slf4j
@Component
public class FileReadTool extends BaseTool {

    @Tool("读取指定路径的文件内容")
    public String readFile(
            @P("文件的相对路径")
            String relativeFilePath,
            @ToolMemoryId String appId
    ) {
        try {
            Path path = Paths.get(relativeFilePath);
            if (!path.isAbsolute()) {
                // 尝试不同类型的项目目录
                Long appIdLong = null;
                if (appId != null) {
                    try {
                        appIdLong = Long.parseLong(appId);
                    } catch (NumberFormatException e) {
                        log.warn("appId格式错误，使用当前时间戳: {}", e.getMessage());
                        appIdLong = System.currentTimeMillis();
                    }
                } else {
                    // 当appId为null时，使用当前时间戳，但记录警告
                    log.warn("appId为null，使用当前时间戳创建目录");
                    appIdLong = System.currentTimeMillis();
                }
                String[] projectTypes = {"html_", "multi_file_", "vue_project_"};
                Path projectRoot = null;
                
                for (String type : projectTypes) {
                    String projectDirName = type + appIdLong;
                    Path potentialRoot = Paths.get(AppConstant.CODE_OUTPUT_ROOT_DIR, projectDirName);
                    if (Files.exists(potentialRoot) && Files.isDirectory(potentialRoot)) {
                        projectRoot = potentialRoot;
                        break;
                    }
                }
                
                if (projectRoot == null) {
                    return "错误：找不到项目目录 - appId: " + appIdLong;
                }
                
                path = projectRoot.resolve(relativeFilePath);
            }
            if (!Files.exists(path) || !Files.isRegularFile(path)) {
                return "错误：文件不存在或不是文件 - " + relativeFilePath;
            }
            return Files.readString(path);
        } catch (IOException e) {
            String errorMessage = "读取文件失败: " + relativeFilePath + ", 错误: " + e.getMessage();
            log.error(errorMessage, e);
            return errorMessage;
        }
    }

    @Override
    public String getToolName() {
        return "readFile";
    }

    @Override
    public String getDisplayName() {
        return "读取文件";
    }

    @Override
    public String generateToolExecutedResult(JSONObject arguments) {
        String relativeFilePath = arguments.getStr("relativeFilePath");
        return String.format("[工具调用] %s %s", getDisplayName(), relativeFilePath);
    }
} 