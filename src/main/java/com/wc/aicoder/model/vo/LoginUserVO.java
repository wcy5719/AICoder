package com.wc.aicoder.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/*
    用户登录有单独的封装模式
 */
@Data
public class LoginUserVO implements Serializable {

    private Long id;

    private String userAccount;

    private String userName;

    private String userAvatar;

    private String userRole;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    private static final long serialVersionUID = 1L;
}
