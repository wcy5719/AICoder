package com.wc.aicoder.langgraph4j.model;

import com.wc.aicoder.langgraph4j.ai.CodeQualityCheckService;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QualityResult implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Boolean isValid; //注意这里是Boolean而不是boolean，Lombok配合的是类，而boolean只是一个基本属性，不是类

    private List<String> errors;

    private List<String> suggestions;
}
