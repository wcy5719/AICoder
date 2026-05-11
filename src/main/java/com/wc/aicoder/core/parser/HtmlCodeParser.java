package com.wc.aicoder.core.parser;


import com.wc.aicoder.ai.model.HtmlCodeResult;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/*
    HTML单文件提取器
 */

public class HtmlCodeParser implements CodeParser<HtmlCodeResult>{

    private static final Pattern HTML_CODE_PATTERN = Pattern.compile("```html\\s*\\n([\\s\\S]*?)```", Pattern.CASE_INSENSITIVE);

    @Override
    public HtmlCodeResult parse(String codeContent){

        HtmlCodeResult result = new HtmlCodeResult();

        String htmlCode = extractHtmlCode(codeContent);
        if(htmlCode != null && !htmlCode.trim().isEmpty()){

            result.setHtmlCode(htmlCode);
        }else {
            result.setHtmlCode(codeContent);
        }
        return result;

    }

    private String extractHtmlCode(String codeContent){//利用Marcher的一个内容提取器

        Matcher matcher = HTML_CODE_PATTERN.matcher(codeContent);

        if(matcher.find()){

            return matcher.group(1);
        }
        return null;
    }
}
