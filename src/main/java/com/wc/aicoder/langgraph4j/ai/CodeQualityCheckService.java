package com.wc.aicoder.langgraph4j.ai;


import com.wc.aicoder.langgraph4j.model.QualityResult;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;

public interface CodeQualityCheckService {

    @SystemMessage(fromResource = "prompt/code-quality-check-system-prompt.txt")
    QualityResult check(@UserMessage String  systemMessage);
    
    // 新增方法：返回原始 JSON 字符串，避免 LangChain4j 反序列化问题
    @SystemMessage("你是一个代码质量检查助手。请分析以下代码，并只返回 JSON 格式的质量检查结果。严格要求：只返回纯 JSON，不要任何额外文本、Markdown 格式或解释。")
    String checkJson(@UserMessage String codeContent);

}
