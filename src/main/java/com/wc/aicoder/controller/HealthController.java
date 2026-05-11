package com.wc.aicoder.controller;

import com.wc.aicoder.common.BaseResponse;
import com.wc.aicoder.common.ResultUtils;
import jdk.jfr.Registered;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/health")
public class HealthController {

    @GetMapping("/")
    public BaseResponse<String> healthCheck(){

        return ResultUtils.success("ok");
    }

}
