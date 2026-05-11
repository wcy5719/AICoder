package com.wc.aicoder.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/*
    将用户信息脱敏以后封装起来
 */
@Data
public class UserVO implements Serializable {

    private Long id;

    private String userAccount;

    private String userName;

    private String userProfile;

    private LocalDateTime registerTime;

    private static final long serialVersionUID = 1L;
}
