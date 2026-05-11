package com.wc.aicoder.ai.model.message;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


//流失响应消息的实体类
@Data
@AllArgsConstructor
@NoArgsConstructor
public class StreamMessage {

    private String type;
}
