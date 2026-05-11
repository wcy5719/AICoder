package com.wc.aicoder.local;

import cn.hutool.core.io.FileUtil;
import com.wc.aicoder.ai.tools.ExitTool;
import com.wc.aicoder.ai.tools.FileDeleteTool;
import com.wc.aicoder.ai.tools.FileDirReadTool;
import com.wc.aicoder.ai.tools.FileModifyTool;
import com.wc.aicoder.ai.tools.FileReadTool;
import com.wc.aicoder.ai.tools.FileWriteTool;
import com.wc.aicoder.ai.tools.ToolExecutionListener;
import com.wc.aicoder.constant.AppConstant;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.store.memory.chat.ChatMemoryStore;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import reactor.core.Disposable;
import reactor.core.publisher.Flux;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 纯模型能力测试：不使用系统提示词，仅依赖“手工完整用户提示词 + 工具调用”。
 */
@SpringBootTest
@Slf4j
class ManualPromptModelCapabilityTest {

    interface ManualPromptAgent {
        Flux<String> generate(@MemoryId String appId, @UserMessage String userMessage);
    }

    private static final String[] REQUIRED_FILES = {
            "package.json",
            "vite.config.js",
            "index.html",
            "src/main.js",
            "src/App.vue",
            "src/router/index.js",
            "src/pages/Home.vue",
            "src/pages/About.vue"
    };

    @Resource(name = "reasoningChatModelPrototype")
    private ChatModel reasoningChatModel;

    @Resource(name = "reasoningStreamingChatModelPrototype")
    private StreamingChatModel reasoningStreamingChatModel;

    @Resource
    private ChatMemoryStore chatMemoryStore;

    @Resource
    private FileWriteTool fileWriteTool;
    @Resource
    private FileReadTool fileReadTool;
    @Resource
    private FileDirReadTool fileDirReadTool;
    @Resource
    private FileModifyTool fileModifyTool;
    @Resource
    private FileDeleteTool fileDeleteTool;
    @Resource
    private ExitTool exitTool;
    
    @Resource
    private ToolExecutionListener toolExecutionListener;

    @Test
    void should_generate_complete_vue_project_with_manual_full_prompt() throws Exception {
        String appId = String.valueOf(System.currentTimeMillis());
        String projectDir = AppConstant.CODE_OUTPUT_ROOT_DIR + "/vue_project_" + appId;
        FileUtil.del(projectDir);
        toolExecutionListener.clearRecords(appId);

        ManualPromptAgent agent = AiServices.builder(ManualPromptAgent.class)
                .chatModel(reasoningChatModel)
                .streamingChatModel(reasoningStreamingChatModel)
                .chatMemoryProvider(memoryId -> MessageWindowChatMemory.builder()
                        .id(memoryId)
                        .chatMemoryStore(chatMemoryStore)
                        .maxMessages(30)
                        .build())
                .tools(fileWriteTool, fileReadTool, fileDirReadTool, fileModifyTool, fileDeleteTool, exitTool)
                .maxSequentialToolsInvocations(60)
                .build();

        String prompt = """
                你现在只需要通过工具调用生成一个可运行的 Vue3 + Vite 商品展示项目。
                必须满足：
                1) 必须创建且非空文件：
                   - package.json
                   - vite.config.js
                   - index.html
                   - src/main.js
                   - src/App.vue
                   - src/router/index.js
                   - src/pages/Home.vue
                   - src/pages/About.vue
                2) Home.vue 必须有商品列表，字段至少包含：商品名称、价格、加入购物车按钮
                3) App.vue 必须有导航，包含：首页、关于、购物车入口文案
                4) About.vue 说明这是商品展示项目，包含至少一个“商品”或“product”关键词
                5) router/index.js 只配置 / 和 /about 两个路由
                6) 每写完关键文件可用 readFile/readDir 自检，若有问题用 modifyFile 修正
                7) 完成后调用 exit 结束
                注意：不要输出解释文字，只做工具调用。
                """;

        log.info("开始纯模型能力测试(手工完整提示词), appId={}", appId);
        CountDownLatch latch = new CountDownLatch(1);
        AtomicBoolean completed = new AtomicBoolean(false);
        AtomicBoolean hasChunk = new AtomicBoolean(false);
        AtomicBoolean hasToolActivity = new AtomicBoolean(false);
        AtomicReference<Throwable> streamError = new AtomicReference<>();

        Disposable subscription = agent.generate(appId, prompt)
                .subscribe(
                        chunk -> {
                            hasChunk.set(true);
                            if (chunk != null && !chunk.isBlank()) {
                                log.info("模型流片段: {}", chunk.length() > 120 ? chunk.substring(0, 120) + "..." : chunk);
                            }
                        },
                        error -> {
                            streamError.set(error);
                            latch.countDown();
                        },
                        () -> {
                            completed.set(true);
                            latch.countDown();
                        }
                );

        boolean finished = latch.await(8, TimeUnit.MINUTES);
        List<String> events = toolExecutionListener.getEventLogs(appId);
        if (!events.isEmpty()) {
            hasToolActivity.set(true);
            log.info("工具事件总数: {}", events.size());
            int start = Math.max(events.size() - 10, 0);
            log.info("工具事件尾部: {}", events.subList(start, events.size()));
        }
        if (!finished) {
            subscription.dispose();
            throw new RuntimeException("模型流在8分钟内未终止。hasChunk="
                    + hasChunk.get() + ", hasToolActivity=" + hasToolActivity.get() + ", toolEvents=" + events.size());
        }
        if (streamError.get() != null) {
            throw new RuntimeException("模型流异常终止: " + streamError.get().getMessage(), streamError.get());
        }
        assertTrue(completed.get(), "模型流未完成");

        File root = new File(projectDir);
        assertTrue(root.exists() && root.isDirectory(), "项目目录未生成: " + projectDir);

        for (String relativePath : REQUIRED_FILES) {
            File file = new File(projectDir, relativePath);
            assertTrue(file.exists() && file.isFile(), "缺失文件: " + relativePath);
            assertTrue(file.length() > 0, "文件为空: " + relativePath);
        }

        String merged = Files.readString(Path.of(projectDir, "src/pages/Home.vue"))
                + Files.readString(Path.of(projectDir, "src/pages/About.vue"))
                + Files.readString(Path.of(projectDir, "src/App.vue"));
        String lower = merged.toLowerCase();
        assertTrue(lower.contains("商品") || lower.contains("product"), "未命中商品语义关键词");
        assertTrue(lower.contains("价格") || lower.contains("price"), "未命中价格语义关键词");
        assertTrue(lower.contains("购物车") || lower.contains("cart"), "未命中购物车语义关键词");
    }
}
