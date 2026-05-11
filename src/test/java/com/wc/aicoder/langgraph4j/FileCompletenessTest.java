package com.wc.aicoder.langgraph4j;

import com.wc.aicoder.langgraph4j.node.CodeGeneratorNode;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;

public class FileCompletenessTest {

    @Test
    public void testFileCompletenessCheck() throws Exception {
        System.out.println("=== 开始文件完整性检查测试 ===");
        
        // 创建测试目录
        String testDir = "/Users/WangChenYang/IdeaProjects/实战项目/AiCoder/tmp/test_empty_files";
        File dir = new File(testDir);
        dir.mkdirs();
        
        // 创建空文件
        createEmptyFile(testDir + "/package.json");
        createEmptyFile(testDir + "/vite.config.js");
        createEmptyFile(testDir + "/index.html");
        
        // 创建目录结构
        new File(testDir + "/src").mkdirs();
        new File(testDir + "/src/pages").mkdirs();
        new File(testDir + "/src/router").mkdirs();
        
        // 创建空文件
        createEmptyFile(testDir + "/src/main.js");
        createEmptyFile(testDir + "/src/App.vue");
        createEmptyFile(testDir + "/src/router/index.js");
        createEmptyFile(testDir + "/src/pages/Home.vue");
        createEmptyFile(testDir + "/src/pages/About.vue");
        
        System.out.println("创建了空文件，开始检查...");
        
        // 调用文件完整性检查
        CodeGeneratorNode.checkAndCompleteVueProjectFiles(testDir, "test-app-id", null, "测试Vue项目");
        
        // 检查文件是否被补全
        System.out.println("检查补全结果...");
        checkFileContent(testDir + "/package.json");
        checkFileContent(testDir + "/vite.config.js");
        checkFileContent(testDir + "/index.html");
        checkFileContent(testDir + "/src/main.js");
        checkFileContent(testDir + "/src/App.vue");
        checkFileContent(testDir + "/src/router/index.js");
        checkFileContent(testDir + "/src/pages/Home.vue");
        checkFileContent(testDir + "/src/pages/About.vue");
        
        System.out.println("=== 文件完整性检查测试完成 ===");
    }
    
    private void createEmptyFile(String filePath) throws IOException {
        File file = new File(filePath);
        file.createNewFile();
        System.out.println("创建空文件: " + filePath);
    }
    
    private void checkFileContent(String filePath) {
        File file = new File(filePath);
        if (file.exists() && file.length() > 0) {
            System.out.println("✅ 文件已补全: " + filePath + " (" + file.length() + " 字节)");
        } else {
            System.out.println("❌ 文件未补全: " + filePath);
        }
    }
}
