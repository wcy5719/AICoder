package com.wc.aicoder.model.dto.user;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/*
    用户登陆请求的数据封装：登陆只需要知道账户和密码即可
 */
@Data
public class UserLoginRequest implements Serializable {

    @Serial
    private static final long serialVersionUID = 3191241716373120793L;

    private String userAccount;

    private String userPassword;



}
