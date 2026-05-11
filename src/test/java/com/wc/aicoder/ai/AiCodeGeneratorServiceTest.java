package com.wc.aicoder.ai;

import com.wc.aicoder.AiCoderApplication;
import com.wc.aicoder.ai.aiservice.AiCodeGenTypeRoutingService;
import com.wc.aicoder.ai.aiservice.AiCodeGeneratorService;
import com.wc.aicoder.ai.model.HtmlCodeResult;
import com.wc.aicoder.ai.model.MultiFileCodeResult;
import com.wc.aicoder.model.enums.CodeGenTypeEnum;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(classes = AiCoderApplication.class)
@ActiveProfiles("test")

public class AiCodeGeneratorServiceTest {

    @Resource
    private AiCodeGeneratorService aiCodeGeneratorService;

    @Resource
    private AiCodeGenTypeRoutingService aiCodeGenTypeRoutingService;

    @Test
    void generate(){

        HtmlCodeResult result = aiCodeGeneratorService.generateHtmlCodeResult("0", "做一个个人博客，不超过20行");

        Assertions.assertNotNull(result); // 验证返回结果不为空
        
        // 输出生成的代码到控制台
        System.out.println("=== 生成的HTML代码 ===");
        System.out.println(result.getHtmlCode());
        System.out.println("\n=== 生成代码的描述 ===");
        System.out.println(result.getDescription());

    }

    @Test
    void generateMultiFileCode(){

        MultiFileCodeResult result = aiCodeGeneratorService.generateMultiFileCodeResult("0", "做一个个人博客的留言板");
        Assertions.assertNotNull(result);
        
        // 输出生成的代码到控制台
        System.out.println("=== 生成的HTML代码 ===");
        System.out.println(result.getHtmlCode());
        System.out.println("\n=== 生成的CSS代码 ===");
        System.out.println(result.getCssCode());
        System.out.println("\n=== 生成的JavaScript代码 ===");
        System.out.println(result.getJsCode());
        System.out.println("\n=== 生成代码的描述 ===");
        System.out.println(result.getDescription());
    }

    @Test
    void testChatMemory(){

        HtmlCodeResult result = aiCodeGeneratorService.generateHtmlCodeResult("0", "做一个博客网站，总代码量不超过20行");

        System.out.println(result);

        Assertions.assertNotNull(result);

        result = aiCodeGeneratorService.generateHtmlCodeResult("0", "不要生成网站，告诉我你还记得刚刚我要让你做什么吗");

        System.out.println(result);

    }

//    @Test
//    void testChat(){
//
//        CodeGenTypeEnum typeEnum = aiCodeGenTypeRoutingService.routeCodeGenType("做一个简单个人介绍页面");
//
//        HtmlCodeResult result = aiCodeGeneratorService.generateHtmlCodeResult("做一个简单的个人介绍页面",typeEnum.getValue());
//    }
}
