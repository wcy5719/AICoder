package com.wc.aicoder.model.dto.user;

import lombok.Data;

import java.io.Serializable;

/*
    用户更新自己的个人信息无非就是更新一下头像，名字，个人简介什么的
 */
@Data
public class UserUpdateRequest implements Serializable {

    private Long id;

    private String userName;

    private String userAvatar;

    private String userRole;

    private static final long serialVersionUID = 1L;
}
