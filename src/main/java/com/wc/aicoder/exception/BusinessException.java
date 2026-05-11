package com.wc.aicoder.exception;

import lombok.Getter;

@Getter
public class BusinessException extends RuntimeException{

    /*
        错误码
     */
    private final int code;
    /*
        三种多态形式的方法：提供多种形式下的报错
     */

    public BusinessException(int code,String message) {
        super(message);//这个super方法是干嘛的
        this.code = code;
    }

    public BusinessException(ErrorCode errorCode){
        super(errorCode.getMessage());
        this.code = errorCode.getCode();
    }

    public BusinessException(ErrorCode errorCode,String message){

        super(message);
        this.code = errorCode.getCode();
    }
}
