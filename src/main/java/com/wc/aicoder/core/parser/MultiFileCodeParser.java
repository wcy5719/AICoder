package com.wc.aicoder.core.parser;

import com.wc.aicoder.ai.model.HtmlCodeResult;
import com.wc.aicoder.ai.model.MultiFileCodeResult;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MultiFileCodeParser implements CodeParser<MultiFileCodeResult> {

    private static final Pattern HTML_CODE_PATTERN = Pattern.compile("```(?:html)?\\s*\\n([\\s\\S]*?)```", Pattern.CASE_INSENSITIVE);
    private static final Pattern CSS_CODE_PATTERN = Pattern.compile("```css\\s*\\n([\\s\\S]*?)```", Pattern.CASE_INSENSITIVE);
    private static final Pattern JS_CODE_PATTERN = Pattern.compile("```(?:js|javascript)\\s*\\n([\\s\\S]*?)```", Pattern.CASE_INSENSITIVE);
    private static final Pattern STYLE_TAG_PATTERN = Pattern.compile("<style[\\s\\S]*?>([\\s\\S]*?)</style>", Pattern.CASE_INSENSITIVE);
    private static final Pattern SCRIPT_TAG_PATTERN = Pattern.compile("<script[\\s\\S]*?>([\\s\\S]*?)</script>", Pattern.CASE_INSENSITIVE);

    @Override
    public MultiFileCodeResult parse(String codeContent){

        MultiFileCodeResult multiFileCodeResult = new MultiFileCodeResult();

        String htmlCode = extractCodeByPattern(codeContent,HTML_CODE_PATTERN);
        String cssCode = extractCodeByPattern(codeContent,CSS_CODE_PATTERN);
        String jsCode = extractCodeByPattern(codeContent,JS_CODE_PATTERN);

        if (htmlCode == null && codeContent.contains("<!DOCTYPE html>")) {
            htmlCode = codeContent;
            String styleCode = extractCodeByPattern(codeContent, STYLE_TAG_PATTERN);
            if (styleCode != null && cssCode == null) {
                cssCode = styleCode;
            }
            String scriptCode = extractCodeByPattern(codeContent, SCRIPT_TAG_PATTERN);
            if (scriptCode != null && jsCode == null) {
                jsCode = scriptCode;
            }
        }

        if(multiFileCodeResult != null && htmlCode != null && !htmlCode.trim().isEmpty()){
            multiFileCodeResult.setHtmlCode(htmlCode);
        }
        if(multiFileCodeResult != null && cssCode != null && !cssCode.trim().isEmpty()){
            multiFileCodeResult.setCssCode(cssCode);
        }
        if(multiFileCodeResult != null && jsCode != null && !jsCode.trim().isEmpty()){
            multiFileCodeResult.setJsCode(jsCode);
        }

        return multiFileCodeResult;
    }

    private String extractCodeByPattern(String codeContent,Pattern pattern){
        Matcher matcher = pattern.matcher(codeContent);
        if(matcher.find()){
            return matcher.group(1);
        }
        return null;
    }
}
