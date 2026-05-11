package com.wc.aicoder.exception;

/*
    一个用于抛出异常的类：条件成立则抛出异常
 */
public class ThrowUtils {

    /*
       抛出异常：1.直接条件异常
     */
    public static void throwIf(boolean condition,RuntimeException runtimeException){
        if(condition){
            throw runtimeException;
        }
    }

    //2.错误码异常
    public static void throwIf(boolean condition,ErrorCode errorCode){

        throwIf(condition,new BusinessException(errorCode));
    }

    //3.错误信息 + 错误码抛出异常
    public static void throwIf(boolean condition,ErrorCode errorCode ,String message){

        throwIf(condition,new BusinessException(errorCode,message));



    }

}
