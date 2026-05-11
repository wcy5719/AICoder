package com.wc.aicoder.ai.aiservice;

import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import reactor.core.publisher.Flux;

/**
 * AI代码修改服务接口
 * 用于对现有代码进行局部修改，而不是重新生成整个项目
 */
public interface AiModifyCodeService {

    /**
     * 修改Vue项目代码（流式响应）
     * @param appId 应用ID
     * @param userMessage 用户的修改需求
     * @return 流式响应
     */
    @SystemMessage(fromResource = "prompt/modify-vue-project-system-prompt.txt")
    Flux<String> modifyVueProjectCodeStream(@MemoryId String appId, @UserMessage String userMessage);

    /**
     * 修改Vue项目代码（非流式）
     * @param appId 应用ID
     * @param userMessage 用户的修改需求
     * @return 修改结果
     */
    @SystemMessage(fromResource = "prompt/modify-vue-project-system-prompt.txt")
    String modifyVueProjectCode(@MemoryId String appId, @UserMessage String userMessage);

    /**
     * 修改HTML项目代码（流式响应）
     * @param appId 应用ID
     * @param userMessage 用户的修改需求
     * @return 流式响应
     */
    @SystemMessage(fromResource = "prompt/modify-html-project-system-prompt.txt")
    Flux<String> modifyHtmlProjectCodeStream(@MemoryId String appId, @UserMessage String userMessage);

    /**
     * 修改 HTML 项目代码（非流式）
     * @param appId 应用ID
     * @param userMessage 用户的修改需求
     * @return 修改结果
     */
    @SystemMessage(fromResource = "prompt/modify-html-project-system-prompt.txt")
    String modifyHtmlProjectCode(@MemoryId String appId, @UserMessage String userMessage);
}
