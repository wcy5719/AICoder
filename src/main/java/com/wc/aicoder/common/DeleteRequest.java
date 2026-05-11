package com.wc.aicoder.common;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

//删除请求也可以进行封装
@Data
public class DeleteRequest implements Serializable {

    private Long id;

    @Serial
    private static final long serialVersionUID = 1L;
}
