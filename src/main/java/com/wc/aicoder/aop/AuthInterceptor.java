package com.wc.aicoder.aop;

import com.wc.aicoder.annotation.AuthCheck;
import com.wc.aicoder.model.entity.User;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/*
    这下就是一个真正的拦截器了
 */
@Aspect
@Component
public class AuthInterceptor {

    @Around("@annotation(authCheck)")//那个annotation是这样用的吗
    public Object around(ProceedingJoinPoint joinPoint, AuthCheck authCheck) throws Throwable {
        String mustRole = authCheck.mustRole();
        RequestAttributes requestAttributes = RequestContextHolder.currentRequestAttributes();
        HttpServletRequest request = ((ServletRequestAttributes) requestAttributes).getRequest();


        return joinPoint.proceed();
    }
}
