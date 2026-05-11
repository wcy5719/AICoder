package com.wc.aicoder.local;

import cn.hutool.core.io.FileUtil;
import com.wc.aicoder.ai.tools.ExitTool;
import com.wc.aicoder.ai.tools.FileDeleteTool;
import com.wc.aicoder.ai.tools.FileDirReadTool;
import com.wc.aicoder.ai.tools.FileModifyTool;
import com.wc.aicoder.ai.tools.FileReadTool;
import com.wc.aicoder.ai.tools.FileWriteTool;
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
import reactor.core.publisher.Flux;

import java.io.File;
import java.time.Duration;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 验证：不使用系统提示词，仅靠用户提示词 + 工具调用，能否生成完整 Vue 项目。
 */
@SpringBootTest
@Slf4j
class NoSystemPromptVueProjectGenerationTest {

    interface NoSystemPromptAgent {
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

    @Test
    void should_generate_complete_vue_project_without_system_prompt() {
        String appId = String.valueOf(System.currentTimeMillis());
        String projectDir = AppConstant.CODE_OUTPUT_ROOT_DIR + "/vue_project_" + appId;
        FileUtil.del(projectDir);

        NoSystemPromptAgent agent = AiServices.builder(NoSystemPromptAgent.class)
                .chatModel(reasoningChatModel)
                .streamingChatModel(reasoningStreamingChatModel)
                .chatMemoryProvider(memoryId -> MessageWindowChatMemory.builder()
                        .id(memoryId)
                        .chatMemoryStore(chatMemoryStore)
                        .maxMessages(20)
                        .build())
                .tools(fileWriteTool, fileReadTool, fileDirReadTool, fileModifyTool, fileDeleteTool, exitTool)
                .maxSequentialToolsInvocations(40)
                .build();

        String prompt = "请创建一个简单的商品展示Vue项目，必须包含首页和关于页，且可直接运行。"
                + "请使用工具创建完整项目文件，完成后调用exit结束。";

        log.info("开始无系统提示词测试, appId={}, prompt={}", appId, prompt);
        agent.generate(appId, prompt)
                .timeout(Duration.ofMinutes(3))
                .doOnNext(chunk -> {
                    if (chunk != null && !chunk.isBlank()) {
                        log.info("AI输出片段: {}", chunk.length() > 120 ? chunk.substring(0, 120) + "..." : chunk);
                    }
                })
                .blockLast();

        File root = new File(projectDir);
        assertTrue(root.exists() && root.isDirectory(), "项目目录未生成: " + projectDir);

        for (String relativePath : REQUIRED_FILES) {
            File file = new File(projectDir, relativePath);
            assertTrue(file.exists() && file.isFile(), "缺失文件: " + relativePath);
            assertTrue(file.length() > 0, "文件为空: " + relativePath);
        }

        log.info("无系统提示词测试完成，已生成文件: {}", Arrays.toString(root.list()));
    }
}
