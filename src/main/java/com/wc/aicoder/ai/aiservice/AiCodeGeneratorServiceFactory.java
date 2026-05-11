package com.wc.aicoder.ai.aiservice;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.wc.aicoder.ai.guardrail.PromptSafetyInputGuardrail;
import com.wc.aicoder.ai.guardrail.RetryOutputGuardrail;
import com.wc.aicoder.ai.tools.*;
import com.wc.aicoder.utils.SpringContextUtil;
import com.wc.aicoder.exception.BusinessException;
import com.wc.aicoder.exception.ErrorCode;
import com.wc.aicoder.model.enums.CodeGenTypeEnum;
import com.wc.aicoder.service.ChatHistoryService;
import dev.langchain4j.agent.tool.ToolExecutionRequest;
import dev.langchain4j.store.memory.chat.ChatMemoryStore;
import dev.langchain4j.data.message.ToolExecutionResultMessage;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.service.AiServices;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;
import java.util.Map;

//工厂类用于实现Service接口类：标准的AiService的开发模式
@Configuration
@Slf4j
public class AiCodeGeneratorServiceFactory {
    private static final Map<CodeGenTypeEnum, String> SYSTEM_PROMPT_RESOURCE_MAP = Map.of(
            CodeGenTypeEnum.HTML, "prompt/codegen-html-system-prompt.txt",
            CodeGenTypeEnum.MULTI_FILE, "prompt/codegen-multi-file-system-prompt.txt",
            CodeGenTypeEnum.VUE_PROJECT, "prompt/codegen-vue-project-system-prompt.txt"
    );

    @Resource(name = "chatModelPrototype")
    private ChatModel deepseekChatModel;

    @Autowired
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

    @Resource(name = "streamingChatModelPrototype")
    private StreamingChatModel streamingChatModel;

    @Resource(name = "reasoningStreamingChatModelPrototype")
    private StreamingChatModel reasoningStreamingChatModel;

    //缓存策略：最大缓存1000个实例，写入后30min过期，访问以后10min过期
    private final Cache<String ,AiCodeGeneratorService> serviceCache = Caffeine.newBuilder()
            .maximumSize(1000)
            .expireAfterWrite(Duration.ofMinutes(30))
            .expireAfterAccess(Duration.ofMinutes(10))
            .removalListener((key,value,cause) ->{
                log.debug("AI实例被移除，缓存键：{}，原因 ：{}",key,cause);
            })
            .build();

    /*
        Bean -> get(appId)//可以兼容老的逻辑 -> get(appId,type) -> creat(appId,type)
     */

    public AiCodeGeneratorService getAiCodeGeneratorService(long appId) {
        return getAiCodeGeneratorService(String.valueOf(appId), CodeGenTypeEnum.HTML);
    }

    public AiCodeGeneratorService getAiCodeGeneratorService(long appId, CodeGenTypeEnum type) {
        return getAiCodeGeneratorService(String.valueOf(appId), type);
    }

    public AiCodeGeneratorService getAiCodeGeneratorService(String appId, CodeGenTypeEnum type) {
        String cacheKey = buildCacheKey(appId, type);
        boolean cacheHit = serviceCache.getIfPresent(cacheKey) != null;
        log.info("AI服务获取, appId={}, type={}, cacheKey={}, cache={}",
                appId, type.getValue(), cacheKey, cacheHit ? "hit" : "miss");
        return serviceCache.get(cacheKey, key -> createAiCodeGeneratorService(appId, type));
    }

    public AiCodeGeneratorService createAiCodeGeneratorService(String appId, CodeGenTypeEnum type) {
        //创建服务实例的几种情况：Vue则创建可以调用工具的模型，HTML则使用普通的模型
        //这里使用了简单的switch case的语法进行构造

        log.info("为appId:{} 创建新的AI服务实例", appId);

        // 构建工具数组
        Object[] tools = new Object[]{
                fileWriteTool,
                fileReadTool,
                fileDirReadTool,
                fileModifyTool,
                fileDeleteTool,
                exitTool
        };

        return switch(type){

            case VUE_PROJECT -> {
                StreamingChatModel reasoningStreamingChatModel = SpringContextUtil.getBean("reasoningStreamingChatModelPrototype",StreamingChatModel.class);
                ChatModel reasoningChatModel = SpringContextUtil.getBean("reasoningChatModelPrototype",ChatModel.class);
                yield AiServices.builder(AiCodeGeneratorService.class)
                        .chatModel(reasoningChatModel)
                        .streamingChatModel(reasoningStreamingChatModel)
                        .chatMemoryProvider(memoryId -> {
                            MessageWindowChatMemory memory = MessageWindowChatMemory.builder()
                                    .id(memoryId)
                                    .chatMemoryStore(chatMemoryStore)
                                    .maxMessages(20)
                                    .build();
                            try {
                                Long memoryIdLong = Long.parseLong(String.valueOf(memoryId));
                                chatHistoryService.loadChatHistoryToMemory(memoryIdLong, memory, 20);
                            } catch (NumberFormatException e) {
                                log.warn("内存ID格式错误，无法加载聊天历史: {}", e.getMessage());
                            }
                            return memory;
                        })
                        .tools(tools)
                        .hallucinatedToolNameStrategy(toolExecutionRequest ->
                                ToolExecutionResultMessage.from(toolExecutionRequest,"Error: there is no tool called" + toolExecutionRequest.name())
                        )
                        .maxSequentialToolsInvocations(50)
                        .inputGuardrails(new PromptSafetyInputGuardrail())
//                        .outputGuardrails(new RetryOutputGuardrail()) 输出拦截器在Flux的响应模式下就不是很合适了
                        .build();
            }

            case HTML,MULTI_FILE->{ 
                StreamingChatModel streamingChatModel = SpringContextUtil.getBean("streamingChatModelPrototype",StreamingChatModel.class);
                ChatModel chatModel = SpringContextUtil.getBean("chatModelPrototype",ChatModel.class);
                yield AiServices.builder(AiCodeGeneratorService.class)
                        .chatModel(chatModel)
                        .streamingChatModel(streamingChatModel)
                        .chatMemoryProvider(memoryId -> {
                            MessageWindowChatMemory memory = MessageWindowChatMemory.builder()
                                    .id(memoryId)
                                    .chatMemoryStore(chatMemoryStore)
                                    .maxMessages(20)
                                    .build();
                            try {
                                Long memoryIdLong = Long.parseLong(String.valueOf(memoryId));
                                chatHistoryService.loadChatHistoryToMemory(memoryIdLong, memory, 20);
                            } catch (NumberFormatException e) {
                                log.warn("内存ID格式错误，无法加载聊天历史: {}", e.getMessage());
                            }
                            return memory;
                        })
                        .tools(tools)
                        .hallucinatedToolNameStrategy(toolExecutionRequest ->
                                ToolExecutionResultMessage.from(toolExecutionRequest,"Error: there is no tool called" + toolExecutionRequest.name())
                        )
                        .maxSequentialToolsInvocations(50)
                        .inputGuardrails(new PromptSafetyInputGuardrail())
//                        .outputGuardrails(new RetryOutputGuardrail()) 输出拦截器在Flux的响应模式下就不是很合适了
                        .build();
            }
            default ->
                throw new BusinessException(ErrorCode.SYSTEM_ERROR,"不支持的代码生成类型:" + type.getValue());
        };
    }

    /**
     * 路由完成后的轻量预热：预先创建并缓存对应类型的AI服务实例。
     * 说明：此处不主动发起模型调用，避免触发不必要的工具执行和额外开销。
     */
    public void prewarmByType(String appId, CodeGenTypeEnum type) {
        try {
            String cacheKey = buildCacheKey(appId, type);
            boolean cacheHitBeforePrewarm = serviceCache.getIfPresent(cacheKey) != null;
            log.info("AI服务预热开始, appId={}, type={}, cacheKey={}, prewarmCache={}",
                    appId, type.getValue(), cacheKey, cacheHitBeforePrewarm ? "hit" : "miss");
            getAiCodeGeneratorService(appId, type);
            String promptResource = SYSTEM_PROMPT_RESOURCE_MAP.getOrDefault(type, "unknown");
            boolean cacheHitAfterPrewarm = serviceCache.getIfPresent(cacheKey) != null;
            log.info("AI服务预热完成, appId={}, type={}, cacheKey={}, prewarmResult={}, systemPrompt={}",
                    appId, type.getValue(), cacheKey, cacheHitAfterPrewarm ? "ready" : "not_ready", promptResource);
        } catch (Exception e) {
            log.warn("AI服务预热失败, appId={}, type={}, reason={}", appId, type.getValue(), e.getMessage());
        }
    }

    private String buildCacheKey(String appId, CodeGenTypeEnum type) {//构造缓存键
        return appId + "_" + type.getValue();//这里id和类型值就派上用场了，它们的组合可以确定为唯一的一组键值对
    }

    @Bean//创建AI代码生成器服务：
    public AiCodeGeneratorService aiCodeGeneratorService() {
        return getAiCodeGeneratorService(0);
    }


}
