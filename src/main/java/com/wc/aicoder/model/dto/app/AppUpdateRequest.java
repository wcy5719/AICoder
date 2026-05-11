package com.wc.aicoder.model.dto.app;


import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

@Data
public class AppUpdateRequest implements Serializable {

    private Long id;//只要是一个请求，就带上请求格式的id

    private String name;

    @Serial
    private static final long serialVersionUID = 1L;
}
