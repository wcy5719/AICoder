package com.wc.aicoder.model.enums;

import cn.hutool.core.util.ObjectUtil;
import lombok.Getter;

/*
    历史对话消息的枚举类型
 */
@Getter
public enum ChatHistoryMessageTypeEnum {

    USER("用户","user"),
    AI("AI","ai");

    private final String text;

    private final String value;

    ChatHistoryMessageTypeEnum(String text, String value) {

        this.text = text;

        this.value = value;

    }

    public static ChatHistoryMessageTypeEnum getEnumByValue(String value) {//根据value获得枚举值

        if(ObjectUtil.isEmpty(value)) {

            return null;
        }

        for(ChatHistoryMessageTypeEnum chatHistoryMessageTypeEnum : ChatHistoryMessageTypeEnum.values()) {

            if(chatHistoryMessageTypeEnum.getValue().equals(value)) {

                return chatHistoryMessageTypeEnum;
            }
        }
        return null;
    }
}
