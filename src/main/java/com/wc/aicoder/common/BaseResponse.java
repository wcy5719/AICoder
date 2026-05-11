package com.wc.aicoder.common;

import com.wc.aicoder.exception.ErrorCode;
import lombok.Data;

import java.io.Serializable;

//通过响应类
@Data
public class BaseResponse<T> implements Serializable {//这个T是个什么东西？？？
    //对于Serializable的思考：是不是接入web的话都需要序列化才能进行传输

    private int code;//响应的状态码

    private T data;//响应的数据

    private String message;//响应消息

    public BaseResponse(int code, T data,String message){

        this.code = code;
        this.data = data;
        this.message = message;
    }

    public BaseResponse(int code, T data){
        this(code,data,"");//这个语法怎么说

    }//响应返回状态码，数据和消息

    public BaseResponse(ErrorCode errorCode){

        this(errorCode.getCode(),null,errorCode.getMessage());//返回错误消息
    }


}
