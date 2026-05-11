package com.wc.aicoder.langgraph4j.ai;

import com.wc.aicoder.langgraph4j.model.ImageCollectionPlan;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;

public interface ImageCollectionPlanService {

    /*
        根据用户的提示词来制定图片搜索计划
        实际上这里也是有决策路由的思想在里面的
     */
    @SystemMessage(fromResource = "prompt/image-collection-plan-system-prompt.txt")
    ImageCollectionPlan planImageCollection(String originalPrompt);
}
