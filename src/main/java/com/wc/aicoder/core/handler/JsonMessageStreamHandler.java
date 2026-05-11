package com.wc.aicoder.core.handler;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.wc.aicoder.ai.model.message.*;
import com.wc.aicoder.ai.tools.BaseTool;
import com.wc.aicoder.ai.tools.ToolManager;
import com.wc.aicoder.model.entity.User;
import com.wc.aicoder.model.enums.ChatHistoryMessageTypeEnum;
import com.wc.aicoder.service.ChatHistoryService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

import java.util.HashSet;
import java.util.Set;

@Slf4j
@Component
public class JsonMessageStreamHandler {

    @Resource
    private ToolManager toolManager;

    /**
     * 处理 TokenStream（VUE_PROJECT）
     * 解析 JSON 消息并重组为完整的响应格式
     *
     * @param originFlux         原始流
     * @param chatHistoryService 聊天历史服务
     * @param appId              应用ID
     * @param loginUser          登录用户
     * @return 处理后的流
     */
    public Flux<String> handle(Flux<String> originFlux,
                               ChatHistoryService chatHistoryService,
                               long appId, User loginUser) {
        // 收集数据用于生成后端记忆格式
        StringBuilder chatHistoryStringBuilder = new StringBuilder();
        // 用于跟踪已经见过的工具ID，判断是否是第一次调用
        Set<String> seenToolIds = new HashSet<>();
        // 用于缓冲不完整的JSON字符串
        StringBuilder jsonBuffer = new StringBuilder();
        return originFlux
                .map(chunk -> {
                    // 解析每个 JSON 消息块
                    return handleJsonMessageChunk(chunk, jsonBuffer, chatHistoryStringBuilder, seenToolIds);
                })
                .filter(StrUtil::isNotEmpty) // 过滤空字串
                .doOnComplete(() -> {
                    // 流式响应完成后，添加 AI 消息到对话历史
                    String aiResponse = chatHistoryStringBuilder.toString();
                    chatHistoryService.addChatMessage(appId, aiResponse, ChatHistoryMessageTypeEnum.AI.getValue(), loginUser.getId());
                })
                .doOnError(error -> {
                    // 如果AI回复失败，也要记录错误消息
                    String errorMessage = "AI回复失败: " + error.getMessage();
                    chatHistoryService.addChatMessage(appId, errorMessage, ChatHistoryMessageTypeEnum.AI.getValue(), loginUser.getId());
                });
    }

    /**
     * 解析并收集 TokenStream 数据
     */
    private String handleJsonMessageChunk(String chunk, StringBuilder jsonBuffer, StringBuilder chatHistoryStringBuilder, Set<String> seenToolIds) {
        // 将当前块添加到缓冲区
        jsonBuffer.append(chunk);
        // 尝试解析缓冲区中的JSON
        try {
            // 检查缓冲区是否包含完整的JSON
            if (isValidJson(jsonBuffer.toString())) {
                String completeJson = jsonBuffer.toString();
                // 清空缓冲区
                jsonBuffer.setLength(0);
                // 解析 JSON
                StreamMessage streamMessage = JSONUtil.toBean(completeJson, StreamMessage.class);
                StreamMessageTypeEnum typeEnum = StreamMessageTypeEnum.getEnumByValue(streamMessage.getType());
                switch (typeEnum) {
                    case AI_RESPONSE -> {
                        AiResponseMessage aiMessage = JSONUtil.toBean(completeJson, AiResponseMessage.class);
                        String data = aiMessage.getData();
                        // 直接拼接响应
                        chatHistoryStringBuilder.append(data);
                        return data;
                    }
                    case TOOL_REQUEST -> {
                        ToolRequestMessage toolRequestMessage = JSONUtil.toBean(completeJson, ToolRequestMessage.class);
                        String toolId = toolRequestMessage.getId();
                        String toolName = toolRequestMessage.getName();
                        // 检查是否是第一次看到这个工具 ID
                        if (toolId != null && !seenToolIds.contains(toolId)) {
                            // 第一次调用这个工具，记录 ID 并完整返回工具信息
                            seenToolIds.add(toolId);
                            // 根据工具名称获取工具实例
                            BaseTool tool = toolManager.getTool(toolName);
                            // 返回格式化的工具调用信息
                            return tool.generateToolRequestResponse();
                        } else {
                            // 不是第一次调用这个工具，直接返回空
                            return "";
                        }
                    }
                    case TOOL_EXECUTED -> {
                        ToolExecuteMessage toolExecutedMessage = JSONUtil.toBean(completeJson, ToolExecuteMessage.class);
                        JSONObject jsonObject = JSONUtil.parseObj(toolExecutedMessage.getArguments());
                        // 根据工具名称获取工具实例
                        String toolName = toolExecutedMessage.getName();
                        BaseTool tool = toolManager.getTool(toolName);
                        String result = tool.generateToolExecutedResult(jsonObject);
                        // 输出前端和要持久化的内容
                        String output = String.format("\n\n%s\n\n", result);
                        chatHistoryStringBuilder.append(output);
                        return output;
                    }
                    default -> {
                        log.error("不支持的消息类型: {}", typeEnum);
                        return "";
                    }
                }
            }
        } catch (Exception e) {
            // JSON解析失败，可能是因为JSON不完整，继续等待
            log.debug("JSON解析失败，继续等待: {}", e.getMessage());
        }
        // 缓冲区中的JSON不完整，返回空字符串
        return "";
    }

    /**
     * 检查字符串是否是有效的JSON
     */
    private boolean isValidJson(String json) {
        try {
            JSONUtil.parseObj(json);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}