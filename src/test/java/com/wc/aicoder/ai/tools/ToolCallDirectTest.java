package com.wc.aicoder.ai.tools;

import com.wc.aicoder.ai.aiservice.AiCodeGeneratorService;
import com.wc.aicoder.ai.aiservice.AiCodeGeneratorServiceFactory;
import com.wc.aicoder.model.enums.CodeGenTypeEnum;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import org.springframework.beans.factory.annotation.Autowired;
import cn.hutool.core.io.FileUtil;
import java.io.File;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Slf4j
public class ToolCallDirectTest {

    @Autowired
    private AiCodeGeneratorServiceFactory aiCodeGeneratorServiceFactory;

    @Test
    public void testWriteFileToolDirectCall() throws InterruptedException {
        // 测试用的appId
        String testAppId = "9999999999";
        
        // 获取AI服务实例
        AiCodeGeneratorService service = aiCodeGeneratorServiceFactory.getAiCodeGeneratorService(testAppId, CodeGenTypeEnum.VUE_PROJECT);
        
        // 构造一个简单的指令，让AI直接调用writeFile工具
        String prompt = "请使用writeFile工具创建一个test.txt文件，内容为'Hello from AI tool call'";
        
        CountDownLatch latch = new CountDownLatch(1);
        
        // 执行代码生成
        service.generateVueProjectCodeStream(testAppId, prompt)
                .doOnComplete(() -> {
                    log.info("AI工具调用完成");
                    latch.countDown();
                })
                .doOnError(error -> {
                    log.error("AI工具调用失败: {}", error.getMessage());
                    latch.countDown();
                })
                .subscribe(
                        chunk -> log.info("收到AI响应: {}", chunk),
                        error -> log.error("订阅错误: {}", error.getMessage()),
                        () -> log.info("订阅完成")
                );
        
        // 等待AI工具调用完成，最多等待2分钟
        boolean completed = latch.await(2, TimeUnit.MINUTES);
        assertTrue(completed, "AI工具调用超时");
        
        // 检查生成的文件
        String expectedDir = System.getProperty("user.dir") + "/tmp/code_output/vue_project_" + testAppId;
        File testFile = new File(expectedDir, "test.txt");
        
        log.info("检查生成的文件: {}", testFile.getAbsolutePath());
        
        // 验证文件存在
        assertTrue(testFile.exists(), "test.txt文件不存在");
        assertTrue(testFile.isFile(), "test.txt不是文件");
        
        // 验证文件内容
        String content = FileUtil.readUtf8String(testFile);
        assertEquals("Hello from AI tool call", content.trim(), "文件内容不匹配");
        
        log.info("✅ AI工具调用测试通过，文件生成成功");
    }
}
