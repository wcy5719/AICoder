package com.wc.aicoder.model.dto.user;

import com.wc.aicoder.common.PageRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;


import java.io.Serializable;

@EqualsAndHashCode(callSuper = true)//这个注解是什么意思？？
@Data
public class UserQueryRequest extends PageRequest implements Serializable {

    private Long id;

    private String username;

    private String userAccount;

    private String userProfile;

    private String userRole;

    private static final long serialVersionUID = 1L;


}
