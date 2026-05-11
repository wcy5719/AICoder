package com.wc.aicoder.core.handler;

import com.wc.aicoder.model.entity.User;
import com.wc.aicoder.model.enums.ChatHistoryMessageTypeEnum;
import com.wc.aicoder.service.ChatHistoryService;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Flux;

/*
    简单的流式处理工具
 */
@Slf4j
public class SimpleTextStreamHandler {

    //将原始的信息流进行处理
    public Flux<String> handle(Flux<String> originFlux, ChatHistoryService chatHistoryService, long appId, User loginUser){

        StringBuilder aiResponseBuilder = new StringBuilder();
        return originFlux
                .map(chunk -> {//收集ai的响应内容
            aiResponseBuilder.append(chunk);
            return chunk;
                })
                .doOnComplete(() -> {//响应完成以后将AI消息添加到历史对话中

                    String aiResponse = aiResponseBuilder.toString();
                    chatHistoryService.addChatMessage(appId,aiResponse, ChatHistoryMessageTypeEnum.AI.getValue(),loginUser.getId());
                })
                .doOnError(error -> {//AI回复失败则也要记录错误信息
                    String errorMessage = "AI回复失败" + error.getMessage();
                    chatHistoryService.addChatMessage(appId,errorMessage,ChatHistoryMessageTypeEnum.AI.getValue(),loginUser.getId());
                });
    }
}
