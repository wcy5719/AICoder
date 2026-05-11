package com.wc.aicoder.model.dto.app;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

//请求部署应用
@Data
public class AppDeployRequest implements Serializable {

    private Long appId;

    @Serial
    private static final long serialVersionUID = 1L;
}
