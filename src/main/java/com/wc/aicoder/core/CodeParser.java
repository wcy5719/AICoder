package com.wc.aicoder.core;

import com.wc.aicoder.ai.model.HtmlCodeResult;
import com.wc.aicoder.ai.model.MultiFileCodeResult;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/*
    代码提取装置:根据不同的代码类型，使用不同的静态方法进行解析
 */
@Deprecated
public class CodeParser {

    /*
        首先定义三种代码的格式
     */
    private static final Pattern HTML_CODE_PATTERN = Pattern.compile("```html\\s*\\n([\\s\\S]*?)```", Pattern.CASE_INSENSITIVE);
    private static final Pattern CSS_CODE_PATTERN = Pattern.compile("```css\\s*\\n([\\s\\S]*?)```", Pattern.CASE_INSENSITIVE);
    private static final Pattern JS_CODE_PATTERN = Pattern.compile("```(?:js|javascript)\\s*\\n([\\s\\S]*?)```", Pattern.CASE_INSENSITIVE);

    //在代码中捕获html格式的代码
    public static HtmlCodeResult parseHtmlCode(String codeContent){

            HtmlCodeResult htmlCodeResult = new HtmlCodeResult();

            String htmlCode = extractHtmlCode(codeContent);
            if(htmlCode!=null && !htmlCode.trim().isEmpty()){

                htmlCodeResult.setHtmlCode(htmlCode);
            }else{

                htmlCodeResult.setHtmlCode(htmlCode.trim());
            }
            return htmlCodeResult;
    }

    //获取多种代码
    public static MultiFileCodeResult parseMultiCodeResult(String codeContent){

        MultiFileCodeResult multiFileCodeResult = new MultiFileCodeResult();

        String htmlCode = extractCodeByPattern(codeContent, HTML_CODE_PATTERN);
        String cssCode = extractCodeByPattern(codeContent,CSS_CODE_PATTERN);
        String jsCode = extractCodeByPattern(codeContent,JS_CODE_PATTERN);

        if(htmlCode!=null && !htmlCode.trim().isEmpty()){
            multiFileCodeResult.setHtmlCode(htmlCode.trim());
        }
        if(cssCode!=null && !cssCode.trim().isEmpty()){
            multiFileCodeResult.setCssCode(cssCode.trim());
        }
        if(jsCode!=null && !jsCode.trim().isEmpty()){
            multiFileCodeResult.setJsCode(jsCode.trim());
        }
        return multiFileCodeResult;
    }

    //代码提取：这里使用Matcher包装类完成
    private static String extractHtmlCode(String codeContent){

        Matcher matcher = HTML_CODE_PATTERN.matcher(codeContent);
        if(matcher.find()){
            return matcher.group(1);
        }
        return null;
    }

    //使用正则表达式进行匹配
    private static String extractCodeByPattern(String codeContent, Pattern pattern){

        Matcher matcher = pattern.matcher(codeContent);
        if(matcher.find()){
            return matcher.group(1);
        }
        return null;
    }
}
