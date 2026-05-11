package com.wc.aicoder.test;

import com.wc.aicoder.core.VueProjectCodeGenerator;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.File;
import java.util.Set;

@SpringBootTest
public class VueProjectGenerationTest {

    @Autowired
    private VueProjectCodeGenerator vueProjectCodeGenerator;

    @Test
    public void testVueProjectGeneration() {
        try {
            // 测试商品相关的用户输入
            String userInput = "一个商品展示网站，需要包含商品列表、商品详情和购物车功能";
            
            // 构建生成目录路径
            String generatedCodeDir = "tmp/code_output/vue_project_test";
            File dir = new File(generatedCodeDir);
            if (dir.exists()) {
                // 清空目录
                deleteDirectory(dir);
            }
            dir.mkdirs();
            
            // 执行代码生成（代码生成AI）
            System.out.println("=== 执行代码生成（代码生成AI）===");
            Set<String> generatedFiles = vueProjectCodeGenerator.generateVueProject(
                "12345",
                "", // 使用空字符串，因为系统提示词已经包含了所有信息
                generatedCodeDir,
                userInput
            );
            
            // 验证项目完整性
            System.out.println("=== 验证项目完整性 ===");
            boolean isComplete = vueProjectCodeGenerator.validateProject(generatedCodeDir);
            
            // 输出结果
            System.out.println("\n=== 测试结果 ===");
            System.out.println("用户输入: " + userInput);
            System.out.println("生成的文件: " + generatedFiles);
            System.out.println("项目是否完整: " + isComplete);
            System.out.println("生成目录: " + generatedCodeDir);
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    private void deleteDirectory(File directory) {
        File[] files = directory.listFiles();
        if (files != null) {
            for (File file : files) {
                if (file.isDirectory()) {
                    deleteDirectory(file);
                } else {
                    file.delete();
                }
            }
        }
        directory.delete();
    }
}