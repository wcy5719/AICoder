package com.wc.aicoder.langgraph4j.ai;

import com.wc.aicoder.langgraph4j.model.ImageCollectionPlan;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;

/*
    图片收集调用Ai接口
    使用AI调用工具收集不同类型的图片资源
 */
public interface ImageCollectionService {

    @SystemMessage(fromResource = "prompt/image-collection-system-prompt.txt")
    ImageCollectionPlan planImageCollection(@UserMessage String userPrompt);

}
