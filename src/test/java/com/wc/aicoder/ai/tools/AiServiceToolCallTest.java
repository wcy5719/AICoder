package com.wc.aicoder.ai.tools;

import com.wc.aicoder.ai.aiservice.AiCodeGeneratorService;
import com.wc.aicoder.ai.aiservice.AiCodeGeneratorServiceFactory;
import com.wc.aicoder.model.enums.CodeGenTypeEnum;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import jakarta.annotation.Resource;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * AI服务工具调用测试类
 */
@SpringBootTest
@ActiveProfiles("test")
@Slf4j
public class AiServiceToolCallTest {

    @Resource
    private AiCodeGeneratorServiceFactory aiCodeGeneratorServiceFactory;

    @Resource
    private FileDirReadTool fileDirReadTool;

    @Resource
    private FileReadTool fileReadTool;

    @Resource
    private FileWriteTool fileWriteTool;

    private static final Long TEST_APP_ID = 888888L;

    @Test
    public void testDirectToolExecution() {
        log.info("测试直接调用FileWriteTool...");

        // 直接调用FileWriteTool
        String testContent = "<template>\n  <div>Test Vue Component</div>\n</template>";
        String result = fileWriteTool.writeFile("test_direct.vue", testContent, TEST_APP_ID.toString());

        log.info("FileWriteTool执行结果: {}", result);

        // 验证文件是否被写入
        String readResult = fileReadTool.readFile("test_direct.vue", TEST_APP_ID.toString());
        log.info("FileReadTool读取结果: {}", readResult);

        if (readResult.contains("Test Vue Component")) {
            log.info("✅ 工具调用测试通过！文件成功写入和读取");
        } else {
            log.error("❌ 工具调用测试失败！文件未能正确写入");
        }
    }

    @Test
    public void testFileDirReadTool() {
        log.info("测试FileDirReadTool...");

        // 先写入一些测试文件
        fileWriteTool.writeFile("test1.txt", "Test content 1", TEST_APP_ID.toString());
        fileWriteTool.writeFile("src/test2.txt", "Test content 2", TEST_APP_ID.toString());

        // 读取根目录
        String rootDir = fileDirReadTool.readDir(".", TEST_APP_ID.toString());
        log.info("根目录内容:\n{}", rootDir);

        // 读取src目录
        String srcDir = fileDirReadTool.readDir("src", TEST_APP_ID.toString());
        log.info("src目录内容:\n{}", srcDir);

        if (rootDir.contains("test1.txt") && srcDir.contains("test2.txt")) {
            log.info("✅ FileDirReadTool测试通过！");
        } else {
            log.error("❌ FileDirReadTool测试失败！");
        }
    }

    @Test
    public void testAiServiceToolCall() {
        log.info("测试AI服务工具调用...");

        // 获取支持工具调用的AI服务
        AiCodeGeneratorService aiService = aiCodeGeneratorServiceFactory
                .getAiCodeGeneratorService(TEST_APP_ID, CodeGenTypeEnum.VUE_PROJECT);

        // 测试提示词，要求AI创建文件
        String testPrompt = "请创建一个简单的Vue组件文件，文件名为AiTestComponent.vue，" +
                "内容包含一个标题为'Hello from AI Tool Test'的div。" +
                "创建完成后，请使用exit工具结束任务。";

        log.info("发送测试提示词: {}", testPrompt);

        // 记录响应块数量
        AtomicInteger chunkCount = new AtomicInteger(0);

        // 调用AI服务
        Flux<String> stream = aiService.generateVueProjectCodeStream(TEST_APP_ID.toString(), testPrompt);

        StepVerifier.create(stream
                        .doOnNext(chunk -> {
                            int count = chunkCount.incrementAndGet();
                            if (count <= 5 || count % 10 == 0) {
                                log.info("收到响应块 #{}: {}", count,
                                        chunk.length() > 100 ? chunk.substring(0, 100) + "..." : chunk);
                            }
                        })
                        .timeout(Duration.ofSeconds(120)))
                .expectNextCount(1)
                .thenConsumeWhile(chunk -> true)
                .verifyComplete();

        log.info("AI服务响应完成，共收到 {} 个响应块", chunkCount.get());

        // 等待一下让文件写入完成
        try {
            Thread.sleep(3000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // 验证文件是否被创建
        String dirResult = fileDirReadTool.readDir(".", TEST_APP_ID.toString());
        log.info("目录内容: {}", dirResult);

        if (dirResult.contains("AiTestComponent.vue")) {
            log.info("✅ AI工具调用测试通过！AI成功创建了文件");

            // 读取文件内容
            String fileContent = fileReadTool.readFile("AiTestComponent.vue", TEST_APP_ID.toString());
            log.info("文件内容: {}", fileContent);
        } else {
            log.error("❌ AI工具调用测试失败！AI未能创建文件");
            log.error("目录中未找到 AiTestComponent.vue 文件");
        }
    }
}
