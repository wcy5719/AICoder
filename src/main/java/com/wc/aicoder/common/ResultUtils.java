package com.wc.aicoder.common;

import com.wc.aicoder.exception.ErrorCode;

//响应结果的工具类
public class ResultUtils {

    //成功的响应
    public static <T> BaseResponse<T> success(T data) {
        return new BaseResponse<>(0,data,"ok");
    }

    //带有错误码的失败响应
    public static BaseResponse<?> error(ErrorCode errorCode){

        return new BaseResponse<>(errorCode);
    }

    //带有错误信息和错误码的失败响应
    public static BaseResponse<?> error(int code, String message){
        return new BaseResponse<>(code,null,message);
    }

    //带有错误码响应
    public static BaseResponse<?> error(ErrorCode errorCode,String message){

        return new BaseResponse<>(errorCode.getCode(),null,message);
    }
}
