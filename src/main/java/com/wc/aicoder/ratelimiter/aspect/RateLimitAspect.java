package com.wc.aicoder.ratelimiter.aspect;

import com.wc.aicoder.exception.BusinessException;
import com.wc.aicoder.exception.ErrorCode;
import com.wc.aicoder.model.entity.User;
import com.wc.aicoder.ratelimiter.annotation.RateLimit;
import com.wc.aicoder.service.UserService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.reflect.MethodSignature;
import org.redisson.api.RRateLimiter;
import org.redisson.api.RateIntervalUnit;
import org.redisson.api.RateType;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.reflect.Method;
import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import static cn.hutool.extra.servlet.ServletUtil.getClientIP;

@Aspect
@Component
@Slf4j
public class RateLimitAspect {

    @Resource
    private ObjectProvider<RedissonClient> redissonClientProvider;

    @Resource
    private UserService userService;

    @Before("@annotation(rateLimit)")
    public void doBefore(JoinPoint joinPoint, RateLimit rateLimit) {
        String key = generateRateLimitKey(joinPoint,rateLimit);
        if (!tryAcquireByRedis(key, rateLimit) && !tryAcquireByLocalWindow(key, rateLimit)) {
            throw new BusinessException(ErrorCode.TOO_MANY_REQUEST,rateLimit.message());
        }
    }

    private final ConcurrentHashMap<String, LocalWindowCounter> localLimiter = new ConcurrentHashMap<>();

    private boolean tryAcquireByRedis(String key, RateLimit rateLimit) {
        try {
            RedissonClient redissonClient = redissonClientProvider.getIfAvailable();
            if (redissonClient == null) {
                return false;
            }
            RRateLimiter rateLimiter = redissonClient.getRateLimiter(key);
            rateLimiter.expire(Duration.ofHours(1));
            rateLimiter.trySetRate(RateType.OVERALL, rateLimit.rate(), rateLimit.rateInterval(), RateIntervalUnit.SECONDS);
            return rateLimiter.tryAcquire(1);
        } catch (Exception e) {
            log.warn("Redis限流不可用，降级为本地限流，key={}, reason={}", key, e.getMessage());
            return false;
        }
    }

    private boolean tryAcquireByLocalWindow(String key, RateLimit rateLimit) {
        long now = System.currentTimeMillis();
        long intervalMs = rateLimit.rateInterval() * 1000L;
        LocalWindowCounter counter = localLimiter.computeIfAbsent(key, k -> new LocalWindowCounter(now, new AtomicInteger(0)));
        synchronized (counter) {
            if (now - counter.windowStartMs >= intervalMs) {
                counter.windowStartMs = now;
                counter.counter.set(0);
            }
            if (counter.counter.get() >= rateLimit.rate()) {
                return false;
            }
            counter.counter.incrementAndGet();
            return true;
        }
    }

    private String generateRateLimitKey(JoinPoint point, RateLimit rateLimit) {

        StringBuilder keyBuilder = new StringBuilder();
        keyBuilder.append("rate_limit");

        if( !rateLimit.key().isEmpty()){
            keyBuilder.append(rateLimit.key()).append(":");
        }

        switch( rateLimit.limitType()){

            case API:
                MethodSignature signature = (MethodSignature) point.getSignature();
                Method method = signature.getMethod();
                keyBuilder.append("api:").append(method.getDeclaringClass().getSimpleName()).append(".").append(method.getName());
                break;

            case USER:
                try{
                    ServletRequestAttributes requestAttributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
                    if(requestAttributes != null){
                        HttpServletRequest request = requestAttributes.getRequest();
                        User loginUser = userService.getLoginUser(request);
                        keyBuilder.append("user:").append(loginUser.getId());

                    }else{

                        keyBuilder.append("ip:").append(getClientIP());
                    }
                }catch (BusinessException e){
                    keyBuilder.append("ip").append(getClientIP());
                }
                break;

            case IP:

                keyBuilder.append("ip:").append(getClientIP());
                break;

            default:

                throw new BusinessException(ErrorCode.TOO_MANY_REQUEST,rateLimit.message());

        }
        return keyBuilder.toString();
    }

    private String getClientIP(){

        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if(attributes == null){
            return "unknown";
        }

        HttpServletRequest request = attributes.getRequest();
        String ip = request.getHeader("x-forwarded-for");
        if(ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)){

            ip = request.getHeader("Proxy-Client-IP");
        }
        if(ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)){
            ip = request.getRemoteAddr();
        }
        if(ip != null && ip.contains(",")){
            ip = ip.split(",")[0].trim();
        }
        return ip != null ? ip : "unknown";
    }

    private static class LocalWindowCounter {
        private volatile long windowStartMs;
        private final AtomicInteger counter;

        private LocalWindowCounter(long windowStartMs, AtomicInteger counter) {
            this.windowStartMs = windowStartMs;
            this.counter = counter;
        }
    }
}
