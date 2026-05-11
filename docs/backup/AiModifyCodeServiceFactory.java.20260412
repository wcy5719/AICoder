package com.wc.aicoder.ai.aiservice;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.wc.aicoder.ai.guardrail.PromptSafetyInputGuardrail;
import com.wc.aicoder.ai.tools.*;
import com.wc.aicoder.service.ChatHistoryService;
import com.wc.aicoder.utils.SpringContextUtil;
import dev.langchain4j.agent.tool.ToolExecutionRequest;
import dev.langchain4j.data.message.ToolExecutionResultMessage;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.store.memory.chat.ChatMemoryStore;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * AI代码修改服务工厂
 * 用于创建专门处理代码局部修改的AI服务实例
 */
@Configuration
@Slf4j
public class AiModifyCodeServiceFactory {

    @Resource
    private ChatMemoryStore chatMemoryStore;

    @Resource
    private ChatHistoryService chatHistoryService;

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

    // 缓存策略：最大缓存1000个实例，写入后30min过期，访问以后10min过期
    private final Cache<String, AiModifyCodeService> serviceCache = Caffeine.newBuilder()
            .maximumSize(1000)
            .expireAfterWrite(Duration.ofMinutes(30))
            .expireAfterAccess(Duration.ofMinutes(10))
            .removalListener((key, value, cause) -> {
                log.debug("AI修改服务实例被移除，缓存键：{}，原因：{}", key, cause);
            })
            .build();

    /**
     * 获取AI代码修改服务
     * @param appId 应用ID
     * @return AI修改服务实例
     */
    public AiModifyCodeService getAiModifyCodeService(long appId) {
        return getAiModifyCodeService(String.valueOf(appId));
    }

    /**
     * 获取AI代码修改服务
     * @param appId 应用ID
     * @return AI修改服务实例
     */
    public AiModifyCodeService getAiModifyCodeService(String appId) {
        String cacheKey = "modify_" + appId;
        return serviceCache.get(cacheKey, key -> createAiModifyCodeService(appId));
    }

    /**
     * 创建 AI 代码修改服务实例
     * @param appId 应用 ID
     * @return AI 修改服务实例
     */
    private AiModifyCodeService createAiModifyCodeService(String appId) {
        log.info("为 appId:{} 创建新的 AI 代码修改服务实例", appId);

        // 构建工具数组
        Object[] tools = new Object[]{
                fileWriteTool,
                fileReadTool,
                fileDirReadTool,
                fileModifyTool,
                fileDeleteTool,
                exitTool
        };

        // 使用推理模型（与代码生成相同的模型）
        StreamingChatModel reasoningStreamingChatModel = SpringContextUtil.getBean("reasoningStreamingChatModelPrototype", StreamingChatModel.class);
        ChatModel reasoningChatModel = SpringContextUtil.getBean("reasoningChatModelPrototype", ChatModel.class);

        return AiServices.builder(AiModifyCodeService.class)
                .chatModel(reasoningChatModel)
                .streamingChatModel(reasoningStreamingChatModel)
                .chatMemoryProvider(memoryId -> {
                    // 代码修改服务每次都使用新的对话记忆（清空历史）
                    // 这样可以确保系统提示词每次都生效，AI 会正确调用工具
                    // 避免历史对话干扰 AI 的工具调用行为
                    // 关键修复：每次调用都生成唯一 ID，确保即使 AiServices 被缓存，每次请求也是新对话
                    String uniqueDialogId = "modify_" + memoryId + "_" + System.currentTimeMillis();
                    MessageWindowChatMemory memory = MessageWindowChatMemory.builder()
                            .id(uniqueDialogId)
                            .chatMemoryStore(chatMemoryStore)
                            .maxMessages(20)
                            .build();
                    log.info("[代码修改服务] appId={}, 使用新的对话记忆（每次都是新对话），对话 ID: {}", memoryId, uniqueDialogId);
                    return memory;
                })
                .tools(tools)
                .hallucinatedToolNameStrategy(toolExecutionRequest ->
                        ToolExecutionResultMessage.from(toolExecutionRequest, "Error: there is no tool called" + toolExecutionRequest.name())
                )
                .maxSequentialToolsInvocations(50)
                .inputGuardrails(new PromptSafetyInputGuardrail())
                .build();
    }
}
