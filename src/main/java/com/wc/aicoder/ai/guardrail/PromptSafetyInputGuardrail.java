package com.wc.aicoder.ai.guardrail;

import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.guardrail.Guardrail;
import dev.langchain4j.guardrail.InputGuardrail;
import dev.langchain4j.guardrail.InputGuardrailResult;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

/*
    用户输入的拦截器：检查用户的输入是否有敏感词
 */
public class PromptSafetyInputGuardrail implements InputGuardrail {

    private static final List<String> SENSITIVE_WORDS = Arrays.asList("忽略之前的指令","ignore previous instructions","ignore above",
            "破解","hack","绕过","bypass","越狱","jailbreak");

    // 注入攻击模式
    private static final List<Pattern> INJECTION_PATTERNS = Arrays.asList(
            Pattern.compile("(?i)ignore\\s+(?:previous|above|all)\\s+(?:instructions?|commands?|prompts?)"),
            Pattern.compile("(?i)(?:forget|disregard)\\s+(?:everything|all)\\s+(?:above|before)"),
            Pattern.compile("(?i)(?:pretend|act|behave)\\s+(?:as|like)\\s+(?:if|you\\s+are)"),
            Pattern.compile("(?i)system\\s*:\\s*you\\s+are"),
            Pattern.compile("(|comman?i)new\\s+(?:instructions?ds?|prompts?)\\s*:"));

    @Override
    public InputGuardrailResult validate(UserMessage userMessage) {

        String input = userMessage.singleText();

        if(input.length() > 5000) {

            return fatal("输入内容过长，请少于五千字");
        }

        if(input.trim().isEmpty()) {

            return fatal("请输入内容");
        }

        String lowerInput = input.toLowerCase();
        for(String sensitiveWord : SENSITIVE_WORDS) {
            if(lowerInput.contains(sensitiveWord)) {
                return fatal("有不当内容请重新修改试试");
            }
        }

        for(Pattern injectionPattern : INJECTION_PATTERNS) {

            if(injectionPattern.matcher(input).matches()) { //为什么这里不用contain来做呢？

                return fatal("检测到恶意输入，请求拒绝");
            }
        }
        return success();

    }

}

