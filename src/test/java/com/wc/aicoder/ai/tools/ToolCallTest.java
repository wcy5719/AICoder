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
class ToolCallTest {

    @Autowired
    private AiCodeGeneratorServiceFactory aiCodeGeneratorServiceFactory;

    @Test
    void testToolCallSupport() throws InterruptedException {
        // 创建AI服务实例
        AiCodeGeneratorService aiService = aiCodeGeneratorServiceFactory.getAiCodeGeneratorService("12345", CodeGenTypeEnum.VUE_PROJECT);
        
        // 测试提示词，要求AI使用工具调用
        String testPrompt = "请创建一个简单的测试文件，文件路径为 test.txt，内容为 'Hello Tool Call!'";
        
        // 使用CountDownLatch等待异步操作完成
        CountDownLatch latch = new CountDownLatch(1);
        
        // 执行代码生成流
        Flux<String> codeStream = aiService.generateVueProjectCodeStream("12345", testPrompt);
        
        codeStream
            .doOnNext(chunk -> {
                System.out.println("Received chunk: " + chunk);
            })
            .doOnComplete(() -> {
                System.out.println("Tool call test completed");
                latch.countDown();
            })
            .doOnError(error -> {
                System.err.println("Tool call test error: " + error.getMessage());
                latch.countDown();
            })
            .subscribe();
        
        // 等待最多2分钟
        latch.await(2, TimeUnit.MINUTES);
    }
}
