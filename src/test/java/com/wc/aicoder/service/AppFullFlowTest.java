package com.wc.aicoder.service;

import com.wc.aicoder.model.dto.app.AppAddRequest;
import com.wc.aicoder.model.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import reactor.core.publisher.Flux;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

@SpringBootTest
class AppFullFlowTest {

    @Autowired
    private AppService appService;

    @Test
    void testFullFlow() throws InterruptedException {
        // 1. 创建应用
        System.out.println("=== 步骤1: 创建应用 ===");
        AppAddRequest appAddRequest = new AppAddRequest();
        appAddRequest.setInitPrompt("创建一个个人博客网站");
        
        User loginUser = new User();
        loginUser.setId(1L);
        
        long appId = appService.createApp(appAddRequest, loginUser);
        System.out.println("应用创建成功，ID: " + appId);
        
        // 2. 生成代码
        System.out.println("\n=== 步骤2: 生成代码 ===");
        String codePrompt = "生成一个包含首页、文章列表和文章详情页的个人博客网站";
        System.out.println("用户指令: " + codePrompt);
        
        CountDownLatch latch = new CountDownLatch(1);
        
        Flux<String> codeStream = appService.chatToGenCode(appId, codePrompt, loginUser);
        codeStream.subscribe(
                code -> System.out.print(code),
                error -> {
                    System.err.println("生成代码时出错: " + error.getMessage());
                    latch.countDown();
                },
                () -> {
                    System.out.println("\n代码生成完成");
                    latch.countDown();
                }
        );
        
        // 等待代码生成完成
        boolean completed = latch.await(180, TimeUnit.SECONDS);
        if (!completed) {
            System.out.println("代码生成超时");
        }
        
        // 3. 部署应用
        System.out.println("\n=== 步骤3: 部署应用 ===");
        String deployUrl = appService.deployApp(appId, loginUser);
        System.out.println("应用部署成功，访问URL: " + deployUrl);
        
        System.out.println("\n=== 完整流程测试完成 ===");
    }
}
