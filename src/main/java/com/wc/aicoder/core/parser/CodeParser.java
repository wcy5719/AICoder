package com.wc.aicoder.core.parser;

//代码解析器的接口，定义一个从原始代码内容中获取解析后的对象结果
public interface CodeParser<T> {

    T parse(String code);
}
