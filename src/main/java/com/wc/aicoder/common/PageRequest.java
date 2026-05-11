package com.wc.aicoder.common;

import lombok.Data;

//将请求视为对象进行封装
@Data
public class PageRequest {

    private int pageNum = 1;//当前的页号

    private int pageSize = 10;//页面大小

    private String sortField;//排序字段

    private String sortOrder = "descend";//排序顺序

}
