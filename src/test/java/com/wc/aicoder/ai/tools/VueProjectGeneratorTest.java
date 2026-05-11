package com.wc.aicoder.ai.tools;

import com.wc.aicoder.ai.aiservice.AiCodeGeneratorService;
import com.wc.aicoder.ai.aiservice.AiCodeGeneratorServiceFactory;
import com.wc.aicoder.model.enums.CodeGenTypeEnum;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import reactor.core.publisher.Flux;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

@SpringBootTest
class VueProjectGeneratorTest {

    @Autowired
    private AiCodeGeneratorServiceFactory aiCodeGeneratorServiceFactory;

    @Test
    void testVueProjectGeneration() throws InterruptedException {
        // 创建AI服务实例
        AiCodeGeneratorService aiService = aiCodeGeneratorServiceFactory.getAiCodeGeneratorService("67890", CodeGenTypeEnum.VUE_PROJECT);
        
        // 简单的Vue项目生成请求
        String testPrompt = "生成一个简单的Vue项目，包含基本的页面结构";
        
        // 使用CountDownLatch等待异步操作完成
        CountDownLatch latch = new CountDownLatch(1);
        
        // 执行代码生成流
        Flux<String> codeStream = aiService.generateVueProjectCodeStream("67890", testPrompt);
        
        codeStream
            .doOnNext(chunk -> {
                System.out.println("Received chunk: " + chunk);
            })
            .doOnComplete(() -> {
                System.out.println("Vue project generation completed");
                latch.countDown();
            })
            .doOnError(error -> {
                System.err.println("Vue project generation error: " + error.getMessage());
                latch.countDown();
            })
            .subscribe();
        
        // 等待最多5分钟
        latch.await(5, TimeUnit.MINUTES);
    }
}
