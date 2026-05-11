package com.wc.aicoder.ai.utils;


import cn.hutool.crypto.digest.DigestUtil;
import cn.hutool.json.JSON;
import cn.hutool.json.JSONUtil;

/*
    根据对象生成缓存key
 */
public class CacheKeyUtils {

    public static String generateKey(Object obj){

        if(obj == null){

            return DigestUtil.md5Hex("null");
        }
        String jsonStr = JSONUtil.toJsonStr(obj);
        return DigestUtil.md5Hex(jsonStr);
    }
}
