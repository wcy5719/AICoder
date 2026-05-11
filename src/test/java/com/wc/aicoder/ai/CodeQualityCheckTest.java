package com.wc.aicoder.ai;

import com.wc.aicoder.langgraph4j.ai.CodeQualityCheckService;
import com.wc.aicoder.langgraph4j.model.QualityResult;
import com.wc.aicoder.utils.SpringContextUtil;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@SpringBootTest
public class CodeQualityCheckTest {

    @Test
    public void testCodeQualityCheck() throws IOException {
        // 测试目录路径
        String projectDir = "/Users/WangChenYang/IdeaProjects/实战项目/AiCoder/tmp/code_output/vue_project_12345";
        
        log.info("开始测试代码质量检查，项目目录: {}", projectDir);
        
        // 读取项目文件内容
        String codeContent = readProjectFiles(projectDir);
        log.info("读取到代码内容长度: {}", codeContent.length());
        
        // 获取质量检查服务
        CodeQualityCheckService qualityCheckService = SpringContextUtil.getBean(CodeQualityCheckService.class);
        log.info("获取到质量检查服务: {}", qualityCheckService.getClass().getName());
        
        // 执行质量检查
        log.info("开始执行质量检查...");
        long startTime = System.currentTimeMillis();
        QualityResult result = qualityCheckService.check(codeContent);
        long endTime = System.currentTimeMillis();
        
        log.info("质量检查完成，耗时: {}ms", endTime - startTime);
        log.info("质量检查结果: {}", result);
        log.info("是否通过: {}", result.getIsValid());
        
        if (!result.getIsValid()) {
            log.info("错误信息:");
            result.getErrors().forEach(error -> log.info("- {}", error));
        }
        
        if (result.getSuggestions() != null && !result.getSuggestions().isEmpty()) {
            log.info("建议:");
            result.getSuggestions().forEach(suggestion -> log.info("- {}", suggestion));
        }
    }
    
    private String readProjectFiles(String projectDir) throws IOException {
        StringBuilder codeContent = new StringBuilder();
        codeContent.append("# 项目文件结构和代码内容\n\n");
        
        File dir = new File(projectDir);
        if (!dir.exists() || !dir.isDirectory()) {
            log.error("项目目录不存在: {}", projectDir);
            return "";
        }
        
        // 递归读取所有文件
        readFilesRecursively(dir, dir, codeContent);
        
        return codeContent.toString();
    }
    
    private void readFilesRecursively(File rootDir, File currentFile, StringBuilder codeContent) throws IOException {
        if (currentFile.isDirectory()) {
            File[] files = currentFile.listFiles();
            if (files != null) {
                for (File file : files) {
                    readFilesRecursively(rootDir, file, codeContent);
                }
            }
        } else {
            // 只读取代码文件
            String fileName = currentFile.getName().toLowerCase();
            if (fileName.endsWith(".html") || fileName.endsWith(".vue") || 
                fileName.endsWith(".js") || fileName.endsWith(".json")) {
                
                String relativePath = currentFile.getAbsolutePath().substring(rootDir.getAbsolutePath().length() + 1);
                codeContent.append("## 文件 " + relativePath + "\n\n");
                
                try (Stream<String> lines = Files.lines(currentFile.toPath())) {
                    String content = lines.collect(Collectors.joining("\n"));
                    codeContent.append(content);
                    codeContent.append("\n\n");
                }
                
                log.info("读取文件: {}", relativePath);
            }
        }
    }
}
