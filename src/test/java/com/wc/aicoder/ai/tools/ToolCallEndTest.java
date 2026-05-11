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
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 工具调用结束流程测试
 */
@SpringBootTest
@ActiveProfiles("test")
@Slf4j
public class ToolCallEndTest {

    @Resource
    private AiCodeGeneratorServiceFactory aiCodeGeneratorServiceFactory;

    @Resource
    private FileDirReadTool fileDirReadTool;

    @Resource
    private FileReadTool fileReadTool;

    private static final Long TEST_APP_ID = 777777L;

    @Test
    public void testToolCallWithExit() {
        log.info("测试AI服务工具调用并正常结束...");

        // 获取支持工具调用的AI服务
        AiCodeGeneratorService aiService = aiCodeGeneratorServiceFactory
                .getAiCodeGeneratorService(TEST_APP_ID, CodeGenTypeEnum.VUE_PROJECT);

        // 测试提示词，要求AI创建文件并使用exit工具结束
        String testPrompt = "请只创建package.json文件，内容如下：\n" +
                "{\n" +
                "  \"name\": \"test-project\",\n" +
                "  \"version\": \"1.0.0\"\n" +
                "}\n" +
                "创建完成后，立即使用exit工具结束任务，不要创建其他文件。";

        log.info("发送测试提示词: {}", testPrompt);

        // 记录响应块数量
        AtomicInteger chunkCount = new AtomicInteger(0);
        AtomicBoolean fileCreated = new AtomicBoolean(false);

        // 调用AI服务
        Flux<String> responseStream = aiService.generateVueProjectCodeStream(TEST_APP_ID.toString(), testPrompt);

        StepVerifier.create(responseStream
                        .doOnNext(chunk -> {
                            int count = chunkCount.incrementAndGet();
                            log.info("收到响应块 #{}: {}", count,
                                    chunk.length() > 100 ? chunk.substring(0, 100) + "..." : chunk);
                            
                            // 检查是否包含文件创建成功的信息
                            if (chunk.contains("文件写入成功") || chunk.contains("package.json")) {
                                fileCreated.set(true);
                            }
                        })
                        .timeout(Duration.ofSeconds(180))) // 增加超时时间到3分钟
                .expectNextCount(1)
                .thenConsumeWhile(chunk -> true)
                .verifyComplete();

        log.info("AI服务响应完成，共收到 {} 个响应块", chunkCount.get());
        log.info("文件是否创建: {}", fileCreated.get());

        // 等待一下让文件写入完成
        try {
            Thread.sleep(2000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // 验证文件是否被创建
        String dirResult = fileDirReadTool.readDir(".", TEST_APP_ID.toString());
        log.info("目录内容: {}", dirResult);

        if (dirResult.contains("package.json")) {
            log.info("✅ AI工具调用测试通过！AI成功创建了文件");

            // 读取文件内容
            String fileContent = fileReadTool.readFile("package.json", TEST_APP_ID.toString());
            log.info("文件内容: {}", fileContent);
        } else {
            log.error("❌ AI工具调用测试失败！AI未能创建文件");
        }
    }
}
