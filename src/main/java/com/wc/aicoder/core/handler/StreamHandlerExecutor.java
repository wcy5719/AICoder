package com.wc.aicoder.core.handler;

import com.wc.aicoder.model.entity.User;
import com.wc.aicoder.model.enums.CodeGenTypeEnum;
import com.wc.aicoder.service.ChatHistoryService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

@Slf4j
@Component
/*
    流处理器执行器：这里根据不同的代码类型使用不同的流处理器

 */
public class StreamHandlerExecutor {

    @Resource
    private JsonMessageStreamHandler jsonMessageStreamHandler;

    public Flux<String> doExecute(Flux<String> originFlux, ChatHistoryService chatHistoryService, long appId, User loginUser, CodeGenTypeEnum codeGenTypeEnum){

        return switch(codeGenTypeEnum){

            case VUE_PROJECT ->//复杂的类型使用注入的组件实现
                jsonMessageStreamHandler.handle(originFlux,chatHistoryService,appId,loginUser);
            case HTML,MULTI_FILE ->//简单的文本处理则使用自定义的流处理器就行了
                new SimpleTextStreamHandler().handle(originFlux,chatHistoryService,appId,loginUser);
            default ->
                // 默认使用简单文本处理器
                new SimpleTextStreamHandler().handle(originFlux,chatHistoryService,appId,loginUser);
        };
    }


}
