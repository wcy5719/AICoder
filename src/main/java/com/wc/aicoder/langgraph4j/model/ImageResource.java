package com.wc.aicoder.langgraph4j.model;

import com.wc.aicoder.langgraph4j.model.enums.ImageCategoryEnum;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ImageResource implements Serializable {

    private ImageCategoryEnum imageCategory; //图片类别

    private String description; //图片描述

    private String url;//图片地址

    @Serial
    private static final long serialVersionUID = 1L;
}
