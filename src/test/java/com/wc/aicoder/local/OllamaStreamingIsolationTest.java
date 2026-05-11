package com.wc.aicoder.local;

import dev.langchain4j.agent.tool.ToolSpecifications;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.chat.response.StreamingChatResponseHandler;
import com.wc.aicoder.ai.tools.ExitTool;
import com.wc.aicoder.ai.tools.FileDeleteTool;
import com.wc.aicoder.ai.tools.FileDirReadTool;
import com.wc.aicoder.ai.tools.FileModifyTool;
import com.wc.aicoder.ai.tools.FileReadTool;
import com.wc.aicoder.ai.tools.FileWriteTool;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 排除法：不经 {@link dev.langchain4j.service.AiServices}、不经 Reactor {@code Flux}，
 * 直连 {@link StreamingChatModel#chat}，观察 Ollama + LangChain4j Ollama 客户端是否能在限时内
 * 产生 partial / complete。
 * <p>
 * 若此处通过而 {@link ManualPromptModelCapabilityTest} 仍挂，问题在 AiServices/TokenStream/Flux 桥；
 * 若此处也挂，问题在模型服务、网络或 OllamaStreamingChatModel 读流。
 * <p>
 * 实测（本机 30B）：带 tools 时首轮可能在约数十秒内仅触发 {@code onCompleteResponse}（{@code hasToolRequests=true}），
 * 而 {@code onPartialResponse}/{@code onPartialToolCall} 计数仍为 0。这与「{@code Flux<String>} 长时间无 onNext」
 * 可以并存：不能仅凭无 chunk 判定 HTTP 流死锁，须看是否最终 {@code onComplete}。
 */
@SpringBootTest
@Slf4j
class OllamaStreamingIsolationTest {

    /** 纯文本流：通常应在数秒内完成（冷启动可能更久）。 */
    private static final int TEXT_ONLY_WAIT_MINUTES = 3;

    /** 带工具定义的首轮响应：可能更慢，但仍应远小于 8 分钟。 */
    private static final int WITH_TOOLS_WAIT_MINUTES = 5;

    @Resource(name = "reasoningStreamingChatModelPrototype")
    private StreamingChatModel reasoningStreamingChatModel;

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
    void raw_streaming_text_only_should_complete_within_deadline() throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        AtomicInteger partialCount = new AtomicInteger();
        AtomicLong firstPartialAt = new AtomicLong(-1L);
        AtomicReference<Throwable> failure = new AtomicReference<>();

        ChatRequest request = ChatRequest.builder()
                .messages(UserMessage.from("只回复两个字母：OK，不要其它内容。"))
                .build();

        long t0 = System.currentTimeMillis();
        reasoningStreamingChatModel.chat(request, new StreamingChatResponseHandler() {
            @Override
            public void onPartialResponse(String token) {
                if (token != null && !token.isBlank()) {
                    partialCount.incrementAndGet();
                    firstPartialAt.compareAndSet(-1L, System.currentTimeMillis() - t0);
                }
            }

            @Override
            public void onCompleteResponse(ChatResponse response) {
                log.info("[隔离-纯文本] onCompleteResponse, partialCount={}, firstPartialMs={}",
                        partialCount.get(), firstPartialAt.get());
                latch.countDown();
            }

            @Override
            public void onError(Throwable err) {
                log.error("[隔离-纯文本] onError", err);
                failure.set(err);
                latch.countDown();
            }
        });

        assertTrue(latch.await(TEXT_ONLY_WAIT_MINUTES, TimeUnit.MINUTES),
                "纯文本直连流在 " + TEXT_ONLY_WAIT_MINUTES + " 分钟内未 onComplete/onError");
        assertNull(failure.get(), () -> "纯文本流错误: " + failure.get());
        log.info("[隔离-纯文本] 总耗时约 {} ms", System.currentTimeMillis() - t0);
    }

    @Test
    void raw_streaming_with_same_tool_specs_should_complete_within_deadline() throws Exception {
        List<dev.langchain4j.agent.tool.ToolSpecification> specs = new ArrayList<>();
        specs.addAll(ToolSpecifications.toolSpecificationsFrom(fileWriteTool));
        specs.addAll(ToolSpecifications.toolSpecificationsFrom(fileReadTool));
        specs.addAll(ToolSpecifications.toolSpecificationsFrom(fileDirReadTool));
        specs.addAll(ToolSpecifications.toolSpecificationsFrom(fileModifyTool));
        specs.addAll(ToolSpecifications.toolSpecificationsFrom(fileDeleteTool));
        specs.addAll(ToolSpecifications.toolSpecificationsFrom(exitTool));

        CountDownLatch latch = new CountDownLatch(1);
        AtomicInteger partialText = new AtomicInteger();
        AtomicInteger partialTool = new AtomicInteger();
        AtomicLong firstEventAt = new AtomicLong(-1L);
        AtomicReference<Throwable> failure = new AtomicReference<>();

        String prompt = "只调用一次 writeFile：relativeFilePath 为 probe.txt，content 为 hello。然后调用 exit。";

        ChatRequest request = ChatRequest.builder()
                .messages(UserMessage.from(prompt))
                .toolSpecifications(specs)
                .build();

        long t0 = System.currentTimeMillis();
        reasoningStreamingChatModel.chat(request, new StreamingChatResponseHandler() {
            @Override
            public void onPartialResponse(String token) {
                if (token != null && !token.isBlank()) {
                    partialText.incrementAndGet();
                    firstEventAt.compareAndSet(-1L, System.currentTimeMillis() - t0);
                }
            }

            @Override
            public void onPartialToolCall(dev.langchain4j.model.chat.response.PartialToolCall partialToolCall) {
                partialTool.incrementAndGet();
                firstEventAt.compareAndSet(-1L, System.currentTimeMillis() - t0);
            }

            @Override
            public void onCompleteResponse(ChatResponse response) {
                boolean hasTools = response.aiMessage() != null && response.aiMessage().hasToolExecutionRequests();
                log.info("[隔离-工具] onCompleteResponse, partialText={}, partialToolEvents={}, hasToolRequests={}",
                        partialText.get(), partialTool.get(), hasTools);
                latch.countDown();
            }

            @Override
            public void onError(Throwable err) {
                log.error("[隔离-工具] onError", err);
                failure.set(err);
                latch.countDown();
            }
        });

        assertTrue(latch.await(WITH_TOOLS_WAIT_MINUTES, TimeUnit.MINUTES),
                "带 ToolSpecifications 的直连流在 " + WITH_TOOLS_WAIT_MINUTES + " 分钟内未结束");
        assertNull(failure.get(), () -> "带工具直连流错误: " + failure.get());
        log.info("[隔离-工具] 总耗时约 {} ms (partialText={}, partialTool={})",
                System.currentTimeMillis() - t0, partialText.get(), partialTool.get());
    }
}
