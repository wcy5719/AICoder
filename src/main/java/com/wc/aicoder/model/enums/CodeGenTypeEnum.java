package com.wc.aicoder.model.enums;

import lombok.Data;
import lombok.Getter;

import java.util.Objects;

@Getter
public enum CodeGenTypeEnum {

    HTML("原生HTML模式","html"),
    MULTI_FILE("原生多文件模式","multi_file"),
    VUE_PROJECT("Vue工程模式","vue_project");

    private final String text;

    private final String value;

    CodeGenTypeEnum(String text, String value) {

        this.text = text;

        this.value = value;
    }
    public static CodeGenTypeEnum getEnumByValue(String value) {

        if(Objects.isNull(value)){

            return null;
        }

        for (CodeGenTypeEnum codeGenTypeEnum : CodeGenTypeEnum.values()) {

            if(codeGenTypeEnum.getValue().equals(value)){

                return codeGenTypeEnum;
            }
        }

        return null;
    }

}
