package com.wc.aicoder.model.entity;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;

import java.io.Serializable;
import java.time.LocalDateTime;

import java.io.Serial;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("app")
public class App implements Serializable {

    @Serial//这个注解用于编译时检查和序列化方法是否正确，可以理解为序列化版本的@Override
    private static final long serialVersionUID = 1L;

    @Id(keyType = KeyType.Auto)
    private Long id;

    @Column("appName")
    private String appName;

    private String cover;

    @Column("codeGenType") //代码生成枚举类型
    private String codeGenType;

    @Column("deployKey")//部署标志
    private String deployKey;

    @Column("deployedTime")//部署时间
    private LocalDateTime deployedTime;

    @Column("userId")
    private Long userId;

    @Column("editTime")
    private LocalDateTime editTime;

    @Column("createTime")
    private LocalDateTime createTime;

    @Column("updateTime")
    private LocalDateTime updateTime;

    @Column("initPrompt")
    private String initPrompt;

    @Column(value = "isDelete" ,isLogicDelete = true)// 启用逻辑删除模式
    private Integer isDelete;




}
