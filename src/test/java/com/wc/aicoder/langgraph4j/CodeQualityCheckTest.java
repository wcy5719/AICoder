package com.wc.aicoder.langgraph4j;

import cn.hutool.core.io.FileUtil;
import com.wc.aicoder.langgraph4j.ai.CodeQualityCheckService;
import com.wc.aicoder.langgraph4j.model.QualityResult;
import com.wc.aicoder.utils.SpringContextUtil;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.File;

/**
 * 代码质量检查测试类
 */
@SpringBootTest
@Slf4j
public class CodeQualityCheckTest {

    @Test
    public void testVueProjectCodeQualityCheck() {
        // 使用一个已存在的Vue项目目录进行测试
        String vueProjectDir = "/Users/WangChenYang/IdeaProjects/实战项目/AiCoder/tmp/code_output/vue_project_1774868023127";
        
        log.info("开始测试Vue项目代码质量检查，目录：{}", vueProjectDir);
        
        File directory = new File(vueProjectDir);
        if (!directory.exists() || !directory.isDirectory()) {
            log.error("Vue项目目录不存在：{}", vueProjectDir);
            return;
        }
        
        // 读取并合并所有代码文件
        String codeContent = readAndConcatenateCodeFiles(vueProjectDir);
        
        if (codeContent == null || codeContent.isEmpty()) {
            log.error("未找到可检查的代码文件");
            return;
        }
        
        log.info("成功读取代码内容，长度：{} 字符", codeContent.length());
        
        // 从Spring上下文中获取CodeQualityCheckService
        CodeQualityCheckService codeQualityCheckService = SpringContextUtil.getBean(CodeQualityCheckService.class);
        
        // 执行代码质量检查
        QualityResult qualityResult = codeQualityCheckService.check(codeContent);
        
        log.info("代码质量检查完成 - 是否通过：{}", qualityResult.getIsValid());
        
        if (!qualityResult.getIsValid()) {
            log.info("检查未通过，错误信息：");
            if (qualityResult.getErrors() != null) {
                qualityResult.getErrors().forEach(error -> log.info("  - {}", error));
            }
            if (qualityResult.getSuggestions() != null) {
                log.info("修复建议：");
                qualityResult.getSuggestions().forEach(suggestion -> log.info("  - {}", suggestion));
            }
        } else {
            log.info("代码质量检查通过！");
        }
    }
    
    private String readAndConcatenateCodeFiles(String generatedCodeDir) {
        File directory = new File(generatedCodeDir);
        if (!directory.exists() || !directory.isDirectory()) {
            log.error("代码目录不存在或者不是目录：{}", generatedCodeDir);
            return "";
        }
        
        StringBuilder codeContent = new StringBuilder();
        codeContent.append("# 项目文件结构和代码内容\n\n");
        
        // 递归遍历文件
        traverseFiles(directory, directory, codeContent);
        return codeContent.toString();
    }
    
    private void traverseFiles(File rootDir, File currentFile, StringBuilder codeContent) {
        if (currentFile.isDirectory()) {
            File[] files = currentFile.listFiles();
            if (files != null) {
                for (File file : files) {
                    traverseFiles(rootDir, file, codeContent);
                }
            }
        } else {
            if (shouldSkipFile(currentFile, rootDir)) {
                return;
            }
            if (isCodeFile(currentFile)) {
                String relativePath = FileUtil.subPath(rootDir.getAbsolutePath(), currentFile.getAbsolutePath());
                codeContent.append("## 文件 ").append(relativePath).append("\n\n");
                String fileContent = FileUtil.readUtf8String(currentFile.getAbsolutePath());
                codeContent.append(fileContent).append("\n\n");
                log.info("读取文件：{}，大小：{} 字节", relativePath, fileContent.length());
            }
        }
    }
    
    private boolean shouldSkipFile(File file, File directory) {
        String relativePath = FileUtil.subPath(directory.getAbsolutePath(), file.getAbsolutePath());
        if (file.getName().startsWith(".")) {
            return true;
        }
        return relativePath.contains("node_modules" + File.separator) ||
               relativePath.contains("dist" + File.separator) ||
               relativePath.contains("target" + File.separator) ||
               relativePath.contains(".git" + File.separator);
    }
    
    private boolean isCodeFile(File file) {
        String fileName = file.getName().toLowerCase();
        return fileName.endsWith(".html") || fileName.endsWith(".htm") ||
               fileName.endsWith(".css") || fileName.endsWith(".js") ||
               fileName.endsWith(".json") || fileName.endsWith(".vue") ||
               fileName.endsWith(".ts") || fileName.endsWith(".jsx") ||
               fileName.endsWith(".tsx");
    }
}
