package com.wc.aicoder.core.saver;

import cn.hutool.core.util.StrUtil;
import com.wc.aicoder.ai.model.MultiFileCodeResult;
import com.wc.aicoder.exception.BusinessException;
import com.wc.aicoder.exception.ErrorCode;
import com.wc.aicoder.model.enums.CodeGenTypeEnum;

public class MultiFileCodeSaverTemplate extends CodeFileSaverTemplate<MultiFileCodeResult> {

    @Override
    protected CodeGenTypeEnum getCodeType() {
        return CodeGenTypeEnum.MULTI_FILE;
    }

    @Override
    protected void saveFiles(MultiFileCodeResult result, String baseDirPath){

        writeToFile(baseDirPath,"index.html",result.getHtmlCode());

        writeToFile(baseDirPath,"style.css",result.getCssCode());

        writeToFile(baseDirPath,"script.js",result.getJsCode());
    }

    @Override
    protected void validateInput(MultiFileCodeResult result) {

        super.validateInput(result);

        if(StrUtil.isBlank(result.getHtmlCode())){

            throw new BusinessException(ErrorCode.SYSTEM_ERROR,"HTML代码不能为空");//至少要用HTML代码
        }
    }
}
