package com.wc.aicoder.langgraph4j.tools;

import com.wc.aicoder.langgraph4j.model.ImageResource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

@SpringBootTest
public class LogoGeneratorToolTest {

    @Autowired
    private LogoGeneratorTool logoGeneratorTool;
    
    @Test
    public void testGenerateLogos() {
        // 测试生成logo
        List<ImageResource> logos = logoGeneratorTool.generateLogos("个人博客，简约风格，蓝色主题");
        
        // 验证结果
        assert logos != null;
        assert !logos.isEmpty();
        assert logos.get(0).getImageCategory() != null;
        assert logos.get(0).getDescription() != null;
        assert logos.get(0).getUrl() != null;
        
        System.out.println("Logo生成测试成功！");
        System.out.println("生成的Logo URL: " + logos.get(0).getUrl());
    }
}
