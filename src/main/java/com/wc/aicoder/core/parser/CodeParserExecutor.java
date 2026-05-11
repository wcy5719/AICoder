package com.wc.aicoder.core.parser;

import cn.hutool.captcha.generator.CodeGenerator;
import com.wc.aicoder.ai.model.HtmlCodeResult;
import com.wc.aicoder.ai.model.MultiFileCodeResult;
import com.wc.aicoder.exception.BusinessException;
import com.wc.aicoder.exception.ErrorCode;
import com.wc.aicoder.model.enums.CodeGenTypeEnum;

public class CodeParserExecutor {

    private static final HtmlCodeParser htmlCodeParser = new HtmlCodeParser();

    private static final MultiFileCodeParser multiFileCodeParser = new MultiFileCodeParser();

    public static Object executeParser(String codeContent, CodeGenTypeEnum codeGenType) {

        return switch (codeGenType){
            case HTML -> htmlCodeParser.parse(codeContent);
            case MULTI_FILE -> multiFileCodeParser.parse(codeContent);
            default -> throw new BusinessException(ErrorCode.SYSTEM_ERROR,"不支持的代码生成类型");
        };
    }


}
