package com.wc.aicoder.ai.guardrail;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.guardrail.OutputGuardrail;
import dev.langchain4j.guardrail.OutputGuardrailResult;

/*
    重试以后的拦截器
 */
public class RetryOutputGuardrail implements OutputGuardrail {

    @Override
    public OutputGuardrailResult validate(AiMessage responseFromLLM){

        String response = responseFromLLM.text();

        if(response==null || response.isEmpty()){
            return reprompt("响应内容为空","请重新生成完整内容");
        }

        if(response.length()<10){
            return reprompt("响应内容过短","请重新生成完整内容");
        }

        if(containsSensitiveContent(response)){

            return reprompt("包含敏感词","请重新生成，避免敏感词");
        }
        return success();
    }

    private boolean containsSensitiveContent(String response){

        String lowerResponse = response.toLowerCase();

        String [] sensitiveWords = {
                "密码","password","secret","token",
                "api key","私钥","证书","credential"
        };
        for(String sensitiveWord : sensitiveWords){

            if(lowerResponse.contains(sensitiveWord)){
                return true;
            }
        }
        return false;
    }
}


