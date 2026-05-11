package com.wc.aicoder.ai.aiservice;

import com.wc.aicoder.ai.model.HtmlCodeResult;
import com.wc.aicoder.ai.model.MultiFileCodeResult;
import com.wc.aicoder.dev.langchain4j.service.TokenStream;
import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import org.apache.el.parser.Token;
import reactor.core.publisher.Flux;

/*
    对于AI Service的开发还是老样子：先定义一个接口，然后使用工厂类去实现这个接口
 */
public interface AiCodeGeneratorService {

    @SystemMessage(fromResource = "prompt/codegen-html-system-prompt.txt")//从资源文件中读取系统提示词
    HtmlCodeResult generateHtmlCodeResult(@MemoryId String appId, @UserMessage String userMessage); //用户给出指令，然后AI根据指令输出Html代码

    @SystemMessage(fromResource = "prompt/codegen-multi-file-system-prompt.txt")
    MultiFileCodeResult generateMultiFileCodeResult(@MemoryId String appId, @UserMessage String userMessage);//多种代码文件生成

    @SystemMessage(fromResource = "prompt/codegen-html-system-prompt.txt")
    Flux<String> generateHtmlCodeStream(@MemoryId String appId, @UserMessage String userMessage);

    @SystemMessage(fromResource = "prompt/codegen-multi-file-system-prompt.txt")
    Flux<String> generateMultiFileCodeStream(@MemoryId String appId, @UserMessage String userMessage);

    @SystemMessage(fromResource = "prompt/codegen-vue-project-system-prompt.txt")
    Flux<String> generateVueProjectCodeStream(@MemoryId String appId, @UserMessage String userMessage);
    
    @SystemMessage(fromResource = "prompt/codegen-theme-analysis-system-prompt.txt")
    String generateCode(@MemoryId String appId, @UserMessage String prompt);
    
    @SystemMessage(fromResource = "prompt/codegen-vue-project-system-prompt.txt")
    dev.langchain4j.model.chat.response.ChatResponse generateVueProjectCode(@MemoryId String appId, @UserMessage String userMessage);


}
