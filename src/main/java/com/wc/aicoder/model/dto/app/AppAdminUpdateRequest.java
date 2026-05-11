package com.wc.aicoder.model.dto.app;

import io.swagger.v3.oas.models.security.SecurityScheme;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/*
    管理员更新应用请求
 */
@Data
public class AppAdminUpdateRequest implements Serializable {

    private Long id;

    private String appName;

    private String cover;

    private Integer priority;

    @Serial
    private static final long serialVersionUID = 1L;
}
