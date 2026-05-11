package com.wc.aicoder.core.saver;

import cn.hutool.core.util.StrUtil;
import com.wc.aicoder.ai.model.HtmlCodeResult;
import com.wc.aicoder.exception.BusinessException;
import com.wc.aicoder.exception.ErrorCode;
import com.wc.aicoder.model.enums.CodeGenTypeEnum;

public class HtmlCodeFileSaverTemplate extends CodeFileSaverTemplate<HtmlCodeResult>{

    @Override
    protected CodeGenTypeEnum getCodeType() {
        return com.wc.aicoder.model.enums.CodeGenTypeEnum.HTML;
    }

    @Override
    protected void saveFiles(HtmlCodeResult result,String baseDirPath){

        writeToFile(baseDirPath,"index.html",result.getHtmlCode());
    }

    @Override
    protected void validateInput(HtmlCodeResult result) {

        super.validateInput(result);

        if(StrUtil.isBlank(result.getHtmlCode())){

            throw new BusinessException(ErrorCode.SYSTEM_ERROR,"HTML 代码不能为空");
        }
    }
}
