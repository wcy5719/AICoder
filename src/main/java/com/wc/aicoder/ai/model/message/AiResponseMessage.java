package com.wc.aicoder.ai.model.message;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
public class AiResponseMessage extends StreamMessage{ //将枚举类型的值填充到实体类对象中去

    private String data;

    public AiResponseMessage(String data){//

        super(StreamMessageTypeEnum.AI_RESPONSE.getValue());
        this.data=data;//
    }
}
