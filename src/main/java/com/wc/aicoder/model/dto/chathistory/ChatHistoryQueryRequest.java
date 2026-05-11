package com.wc.aicoder.model.dto.chathistory;

import com.wc.aicoder.common.PageRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;


import java.io.Serializable;
import java.time.LocalDateTime;

@EqualsAndHashCode(callSuper = true)//这个注解使用来干什么的？
@Data
public class ChatHistoryQueryRequest extends PageRequest implements Serializable {

    private Long id;//对话id

    private String message;//消息内容

    private String messageType;//消息类型

    private Long userId;//用户id

    private Long appId;//应用id

    private LocalDateTime lastCreateTime;//最后一条记录的创建时间，分页查询的时候以此来获取更早的记录

    private static final long serialVersionUID = 1L;


}
