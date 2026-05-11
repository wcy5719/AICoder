package com.wc.aicoder.core.saver;


import cn.hutool.captcha.generator.CodeGenerator;
import com.wc.aicoder.ai.model.HtmlCodeResult;
import com.wc.aicoder.ai.model.MultiFileCodeResult;
import com.wc.aicoder.exception.BusinessException;
import com.wc.aicoder.exception.ErrorCode;
import com.wc.aicoder.model.enums.CodeGenTypeEnum;

import java.io.File;

/*
    执行代码的保存：也就是调用之前已经实现模版方法具体化好了的保存器即可
 */
public class CodeFileSaverExecutor {

    private static final HtmlCodeFileSaverTemplate htmlCodeFileSaverTemplate = new HtmlCodeFileSaverTemplate();

    private static final MultiFileCodeSaverTemplate multiFileCodeSaverTemplate = new MultiFileCodeSaverTemplate();

    public static File executeSaver(Object codeResult, CodeGenTypeEnum codeGenTypeEnum, Long appId) {

        return switch (codeGenTypeEnum){

            case HTML -> htmlCodeFileSaverTemplate.saveCode((HtmlCodeResult) codeResult ,appId);

            case  MULTI_FILE -> multiFileCodeSaverTemplate.saveCode((MultiFileCodeResult) codeResult,appId);

            default ->  throw new BusinessException(ErrorCode.SYSTEM_ERROR,"不支持的代码生成类型" + codeGenTypeEnum);

        };
    }


}
