package com.wc.aicoder.langgraph4j;

import com.wc.aicoder.langgraph4j.model.QualityResult;
import com.wc.aicoder.langgraph4j.node.CodeQualityCheckNode;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class CodeQualityCheckImprovementTest {

    @Test
    void testFileSizeLimit() throws IOException {
        // 创建临时目录
        Path tempDir = Files.createTempDirectory("test_quality_check");
        
        // 创建一个大于1MB的文件 (1024 * 1024 + 100 bytes)
        Path largeFile = tempDir.resolve("large.js");
        byte[] largeContent = new byte[1024 * 1024 + 100];
        Files.write(largeFile, largeContent);
        
        // 创建一个正常大小的文件
        Path normalFile = tempDir.resolve("normal.js");
        Files.writeString(normalFile, "console.log('Hello World');");
        
        // 测试文件读取
        String codeContent = CodeQualityCheckNode.readAndConcatenateCodeFiles(tempDir.toString());
        
        // 验证大文件被跳过，正常文件被包含
        assertFalse(codeContent.contains("large.js"), "大文件应该被跳过");
        assertTrue(codeContent.contains("normal.js"), "正常文件应该被包含");
        
        // 清理临时文件
        Files.deleteIfExists(largeFile);
        Files.deleteIfExists(normalFile);
        Files.deleteIfExists(tempDir);
    }
    
    @Test
    void testFileCountLimit() throws IOException {
        // 创建临时目录
        Path tempDir = Files.createTempDirectory("test_file_count");
        
        // 创建51个文件，超过限制
        for (int i = 0; i < 51; i++) {
            Path file = tempDir.resolve("file" + i + ".js");
            Files.writeString(file, "console.log('File " + i + "');");
        }
        
        // 测试文件读取
        String codeContent = CodeQualityCheckNode.readAndConcatenateCodeFiles(tempDir.toString());
        
        // 验证文件数量被限制
        int fileCount = countOccurrences(codeContent, "## 文件");
        assertTrue(fileCount <= 50, "文件数量应该被限制在50个以内");
        
        // 清理临时文件
        for (int i = 0; i < 51; i++) {
            Files.deleteIfExists(tempDir.resolve("file" + i + ".js"));
        }
        Files.deleteIfExists(tempDir);
    }
    
    private int countOccurrences(String text, String substring) {
        int count = 0;
        int index = 0;
        while ((index = text.indexOf(substring, index)) != -1) {
            count++;
            index += substring.length();
        }
        return count;
    }
}
