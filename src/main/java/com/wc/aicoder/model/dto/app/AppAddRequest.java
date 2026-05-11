package com.wc.aicoder.model.dto.app;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

@Data
public class AppAddRequest implements Serializable {

    /*
        应用名称
     */
    private String appName;

    /*
        初始化应用的prompt提示词
     */
    private String initPrompt;

    @Serial
    private static final long serialVersionUID = 1L;

}
