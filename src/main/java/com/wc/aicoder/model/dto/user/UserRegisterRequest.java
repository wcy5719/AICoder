package com.wc.aicoder.model.dto.user;

import lombok.Data;

import java.io.Serializable;

/*
    注册很好理解：就是用户输入账目名称，然后输入密码再确认密码即可
 */
@Data
public class UserRegisterRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    private String userAccount;

    private String userPassword;

    private String checkPassword;


}
