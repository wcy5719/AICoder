package com.wc.aicoder.test;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;

/**
 * 简单的Mermaid测试类
 */
public class MermaidTest {

    public static void main(String[] args) {
        try {
            // 创建Mermaid代码
            String mermaidCode = "flowchart TD\n" +
                    "    A[开始] --> B{判断条件}\n" +
                    "    B -->|是| C[执行操作]\n" +
                    "    B -->|否| D[结束]\n" +
                    "    C --> D";

            // 创建临时Mermaid文件
            File tempMermaidFile = File.createTempFile("mermaid_", ".mmd");
            FileWriter writer = new FileWriter(tempMermaidFile);
            writer.write(mermaidCode);
            writer.close();
            
            // 创建输出文件
            File outputFile = File.createTempFile("mermaid_", ".png");
            
            // 构建mmdc命令 - 使用完整路径
            String command = "/opt/homebrew/bin/mmdc -i " + tempMermaidFile.getAbsolutePath() + " -o " + outputFile.getAbsolutePath();
            
            System.out.println("执行Mermaid CLI命令: " + command);
            
            // 执行命令
            Process process = Runtime.getRuntime().exec(command);
            
            // 读取标准输出
            readStream(process.getInputStream(), "STDOUT");
            
            // 读取错误输出
            readStream(process.getErrorStream(), "STDERR");
            
            int exitCode = process.waitFor();
            
            // 清理临时文件
            tempMermaidFile.delete();
            
            if (exitCode == 0 && outputFile.exists() && outputFile.length() > 0) {
                System.out.println("Mermaid图表生成成功！");
                System.out.println("生成的图表文件: " + outputFile.getAbsolutePath());
                System.out.println("文件大小: " + outputFile.length() + " bytes");
            } else {
                System.out.println("Mermaid CLI执行失败，退出码: " + exitCode);
                outputFile.delete();
            }
        } catch (Exception e) {
            System.err.println("生成架构图失败: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private static void readStream(InputStream inputStream, String streamName) throws IOException {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream))) {
            String line;
            while ((line = reader.readLine()) != null) {
                System.out.println(streamName + ": " + line);
            }
        }
    }
}