package com.wc.aicoder.ai.model;

import jdk.jfr.Description;
import lombok.Data;

@Description("多个代码文件的生成结果")
@Data
public class MultiFileCodeResult {

    @Description("HTML代码")
    private String htmlCode;

    @Description("CSS代码")
    private String cssCode;

    @Description("JavaScript代码")
    private String jsCode;

    @Description("生成代码的描述")
    private String description;


}
