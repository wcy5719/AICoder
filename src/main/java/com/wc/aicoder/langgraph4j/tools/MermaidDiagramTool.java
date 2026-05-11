package com.wc.aicoder.langgraph4j.tools;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.RuntimeUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpUtil;
import cn.hutool.system.SystemUtil;
import com.wc.aicoder.exception.BusinessException;
import com.wc.aicoder.exception.ErrorCode;
import com.wc.aicoder.langgraph4j.model.ImageResource;
import com.wc.aicoder.langgraph4j.model.enums.ImageCategoryEnum;
import com.wc.aicoder.manager.MinioManager;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Mermaid 架构图生成工具
 * 优先使用本地 Mermaid CLI 工具，失败时使用在线 Mermaid 渲染服务，最后使用 ASCII 图表作为备选
 */
@Slf4j
@Component
public class MermaidDiagramTool {

    @Resource
    private MinioManager cosManager;
    
    @Tool("将 Mermaid 代码转换为架构图图片，用于展示系统结构和技术关系")
    public List<ImageResource> generateMermaidDiagram(@P("Mermaid 图表代码") String mermaidCode, @P("架构图描述") String description) {
        if (StrUtil.isBlank(mermaidCode)) {
            return new ArrayList<ImageResource>();
        }
        try {
            // 优先使用本地Mermaid CLI
            File diagramFile = convertMermaidToSvg(mermaidCode);
            if (diagramFile == null) {
                // 本地CLI失败，使用在线服务
                log.info("本地Mermaid CLI失败，尝试使用在线渲染服务");
                diagramFile = convertMermaidToImageOnline(mermaidCode);
            }
            if (diagramFile == null) {
                // 在线服务失败，使用ASCII图表
                log.info("在线Mermaid渲染服务失败，尝试生成ASCII图表");
                diagramFile = generateAsciiDiagram(mermaidCode);
            }
            if (diagramFile == null) {
                log.warn("Mermaid图表转换失败，返回空结果");
                return new ArrayList<ImageResource>();
            }
            // 上传到MinIO
            String keyName = "/mermaid/" + RandomUtil.randomString(5) + "/" + diagramFile.getName();
            String cosUrl = cosManager.uploadFile(keyName, diagramFile);
            // 清理临时文件
            FileUtil.del(diagramFile);
            if (StrUtil.isNotBlank(cosUrl)) {
                ImageResource resource = ImageResource.builder()
                        .imageCategory(ImageCategoryEnum.ARCHITECTURE)
                        .description(description)
                        .url(cosUrl)
                        .build();
                return Collections.singletonList(resource);
            }
        } catch (Exception e) {
            log.error("生成架构图失败: {}", e.getMessage(), e);
        }
        return new ArrayList<ImageResource>();
    }

    private static final String PUPPETEER_CONFIG_PATH = System.getProperty("user.dir") + "/src/main/resources/puppeteer-config.json";
    
    /**
     * 使用本地Mermaid CLI将Mermaid代码转换为SVG图片
     */
    private File convertMermaidToSvg(String mermaidCode) {
        try {
            // 创建临时输入文件
            File tempInputFile = FileUtil.createTempFile("mermaid_input_", ".mmd", true);
            FileUtil.writeUtf8String(mermaidCode, tempInputFile);
            // 创建临时输出文件
            File tempOutputFile = FileUtil.createTempFile("mermaid_output_", ".svg", true);
            
            // 构建命令，添加配置文件参数
            List<String> command = new ArrayList<>();
            command.add("/opt/homebrew/bin/mmdc");
            command.add("-i");
            command.add(tempInputFile.getAbsolutePath());
            command.add("-o");
            command.add(tempOutputFile.getAbsolutePath());
            command.add("-b");
            command.add("transparent");
            command.add("-p");
            command.add(PUPPETEER_CONFIG_PATH);
            
            log.info("执行Mermaid CLI命令: {}", String.join(" ", command));
            log.info("配置文件路径: {}", PUPPETEER_CONFIG_PATH);
            
            // 创建ProcessBuilder并设置环境变量
            ProcessBuilder pb = new ProcessBuilder(command);
            
            // 获取当前系统环境并复制
            Map<String, String> env = pb.environment();
            env.putAll(System.getenv());  // 复制所有环境变量
            
            // 特别确保PATH包含必要路径
            String path = env.get("PATH");
            if (path != null && !path.contains("/opt/homebrew/bin")) {
                env.put("PATH", "/opt/homebrew/bin:" + path);
            }
            
            // 设置Puppeteer的缓存目录和可执行路径
            String home = System.getProperty("user.home");
            env.put("PUPPETEER_CACHE_DIR", home + "/.cache/puppeteer");
            env.put("PUPPETEER_EXECUTABLE_PATH", "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome");
            
            // 合并错误流和输出流
            pb.redirectErrorStream(true);
            
            // 执行命令
            Process process = pb.start();
            
            // 读取输出
            StringBuilder output = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    output.append(line).append("\n");
                    log.info("Mermaid CLI输出: {}", line);
                }
            }
            
            int exitCode = process.waitFor();
            log.info("Mermaid CLI退出码: {}", exitCode);
            
            // 检查输出文件
            if (!tempOutputFile.exists() || tempOutputFile.length() == 0) {
                FileUtil.del(tempInputFile);
                FileUtil.del(tempOutputFile);
                log.warn("Mermaid CLI执行失败，输出文件不存在或为空");
                log.warn("Mermaid CLI输出: {}", output.toString());
                return null;
            }
            
            // 清理输入文件，保留输出文件供上传使用
            FileUtil.del(tempInputFile);
            log.info("Mermaid图表生成成功，文件大小: {} bytes", tempOutputFile.length());
            return tempOutputFile;
        } catch (Exception e) {
            log.error("使用本地Mermaid CLI生成图表失败: {}", e.getMessage(), e);
            return null;
        }
    }
    
    /**
     * 查找mmdc可执行文件的路径
     */
    private String findMmdcPath() {
        // 尝试常见路径
        String[] possiblePaths = {
            "/opt/homebrew/bin/mmdc",  // Homebrew 安装路径
            "/usr/local/bin/mmdc",     // 传统路径
            "mmdc"                      // 如果 PATH 中有
        };
        
        for (String path : possiblePaths) {
            try {
                ProcessBuilder pb = new ProcessBuilder("which", path);
                Process p = pb.start();
                if (p.waitFor() == 0) {
                    return path;
                }
            } catch (Exception e) {
                // 继续尝试
            }
        }
        return "mmdc"; // 默认
    }

    /**
     * 使用在线Mermaid渲染服务将Mermaid代码转换为图片
     */
    private File convertMermaidToImageOnline(String mermaidCode) {
        try {
            // 对Mermaid代码进行URL编码
            String encodedCode = URLEncoder.encode(mermaidCode, StandardCharsets.UTF_8.toString());
            
            // 使用mermaid.ink在线渲染服务
            String url = "https://mermaid.ink/img/" + encodedCode;
            
            log.info("使用在线Mermaid渲染服务: {}", url);
            
            // 下载生成的图片
            File outputFile = FileUtil.createTempFile("mermaid_", ".png", true);
            HttpUtil.downloadFile(url, outputFile);
            
            if (outputFile.exists() && outputFile.length() > 0) {
                log.info("在线Mermaid渲染服务生成成功，文件大小: {} bytes", outputFile.length());
                return outputFile;
            } else {
                log.warn("在线Mermaid渲染服务执行失败");
                FileUtil.del(outputFile);
                return null;
            }
        } catch (Exception e) {
            log.error("使用在线Mermaid渲染服务生成图表失败: {}", e.getMessage(), e);
            return null;
        }
    }

    /**
     * 生成ASCII图表作为最后的备选方案
     */
    private File generateAsciiDiagram(String mermaidCode) {
        try {
            // 简单的ASCII图表生成逻辑
            StringBuilder asciiDiagram = new StringBuilder();
            asciiDiagram.append("ASCII Diagram\n");
            asciiDiagram.append("=============\n\n");
            asciiDiagram.append("Mermaid代码:\n");
            asciiDiagram.append("-----------\n");
            asciiDiagram.append(mermaidCode);
            asciiDiagram.append("\n\n");
            asciiDiagram.append("由于Mermaid CLI和在线服务都失败，\n");
            asciiDiagram.append("这里显示原始Mermaid代码供参考。\n");
            
            // 创建临时文件
            File outputFile = FileUtil.createTempFile("ascii_diagram_", ".txt", true);
            FileUtil.writeUtf8String(asciiDiagram.toString(), outputFile);
            
            log.info("ASCII图表生成成功，文件大小: {} bytes", outputFile.length());
            return outputFile;
        } catch (Exception e) {
            log.error("生成ASCII图表失败: {}", e.getMessage(), e);
            return null;
        }
    }
}