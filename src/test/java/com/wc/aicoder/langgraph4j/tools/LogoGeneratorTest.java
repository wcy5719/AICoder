package com.wc.aicoder.langgraph4j.tools;

import com.wc.aicoder.langgraph4j.model.ImageResource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.junit.jupiter.api.Test;

import java.util.List;

@SpringBootTest
public class LogoGeneratorTest {

    @Autowired
    private LogoGeneratorTool logoGeneratorTool;
    
    @Test
    public void testGenerateLogos() {
        System.out.println("开始测试Logo生成功能...");
        
        // 测试生成logo
        List<ImageResource> logos = logoGeneratorTool.generateLogos("个人博客，简约风格，蓝色主题");
        
        // 验证结果
        assert logos != null;
        assert !logos.isEmpty();
        
        // 打印结果
        System.out.println("Logo生成测试成功！");
        System.out.println("生成的Logo数量: " + logos.size());
        
        for (int i = 0; i < logos.size(); i++) {
            ImageResource logo = logos.get(i);
            System.out.println("Logo " + (i + 1) + " URL: " + logo.getUrl());
            System.out.println("Logo " + (i + 1) + " 描述: " + logo.getDescription());
        }
    }
}
