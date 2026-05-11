package com.wc.aicoder.model.dto.user;


import lombok.Data;

import java.io.Serializable;

/*
    新增用户的请求:注意和注册区分
 */
@Data
public class UserAddRequest implements Serializable {

    private String username;

    private String userAccount;

    private String userAvatar;

    private String userRole;//角色分为普通用户和管理员，这样就不用重新给admin再弄个dto了

    private String userProfile;

    private static final long serialVersionUID = 1L;
}
