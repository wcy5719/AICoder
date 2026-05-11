package com.wc.aicoder.ai.hello;

import com.wc.aicoder.AiCoderApplication;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

@SpringBootTest
public class AiTest {

    @Autowired
    private ApplicationContext context;

    @Test
    void checkBeans() {
        System.out.println("=== 所有Bean名称 ===");
        String[] beanNames = context.getBeanDefinitionNames();
        for (String name : beanNames) {
            if (name.toLowerCase().contains("chat") ||
                    name.toLowerCase().contains("model") ||
                    name.toLowerCase().contains("ollama")) {
                System.out.println("发现相关Bean: " + name);
            }
        }
    }
}