package com.wc.aicoder.ai.aiservice;


import com.wc.aicoder.model.enums.CodeGenTypeEnum;
import dev.langchain4j.service.SystemMessage;

public interface AiCodeGenTypeRoutingService {

    /*
    让ai根据用户输入的需求来自动选择代码生成的类型，这样可以做到一个输入接口却可以接入多个不同的分支

    这是一个很好的思路：获取需求 -》 分析需求，得到具体要求 -〉 对应到枚举类的不同的要求对应的解决方案（AI识别出来的结果还是得按照系统提示词输出规范结果才行）
    -》 调用不同的功能即可！！牛逼！！
     */
    @SystemMessage(fromResource = "prompt/codegen-routing-system-prompt.txt")
    CodeGenTypeEnum routeCodeGenType(String userPrompt);

}
