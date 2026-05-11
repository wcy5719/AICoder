package com.wc.aicoder.model.enums;

import lombok.Getter;

import java.util.Objects;

@Getter
public enum UserRoleEnum {

    USER("用户","user"),
    ADMIN("管理员","admin");

    private final String text;

    private final String value;

    UserRoleEnum(String text, String value) {
        this.text = text;
        this.value = value;
    }

    public static UserRoleEnum getEnumByValue(String value) {

        if(Objects.isNull(value)){

            return null;
        }

        for (UserRoleEnum enumValue : UserRoleEnum.values()) {

            if(enumValue.getValue().equals(value)){

                return enumValue;
            }
        }

        return null;
    }
}
