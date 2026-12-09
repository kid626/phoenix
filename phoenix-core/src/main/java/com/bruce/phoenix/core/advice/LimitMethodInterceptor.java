package com.bruce.phoenix.core.advice;

import com.bruce.phoenix.common.exception.CommonException;
import com.bruce.phoenix.core.annotation.Limiter;
import com.bruce.phoenix.core.component.limit.RedisZSetLimiterComponent;
import com.bruce.phoenix.core.component.middleware.RedisComponent;
import com.bruce.phoenix.core.model.security.UserAuthentication;
import com.bruce.phoenix.core.util.UserUtil;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.context.annotation.Configuration;

import javax.annotation.Resource;
import java.lang.reflect.Method;

/**
 * @Copyright Copyright © 2024 fanzh . All rights reserved.
 * @Desc
 * @ProjectName phoenix
 * @Date 2024/2/29 15:58
 * @Author Bruce
 */
@Aspect
@Configuration
@Slf4j
public class LimitMethodInterceptor {

    @Resource
    private RedisComponent redisComponent;

    @Around("execution(public * *(..))  && @annotation(com.bruce.phoenix.core.annotation.Limiter)")
    public Object proceed(ProceedingJoinPoint joinPoint) throws Throwable {

        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();
        Limiter limiter = method.getAnnotation(Limiter.class);
        String key = buildKey(limiter, method, joinPoint.getArgs());
        log.info("key={}", key);
        RedisZSetLimiterComponent limiterComponent = new RedisZSetLimiterComponent(redisComponent, limiter.count(), limiter.expire());
        if (limiterComponent.isLimited(key)) {
            throw new CommonException(limiter.message());
        }
        return joinPoint.proceed();
    }

    /**
     * 组装限流 key：注解 key + 方法定位 + 当前用户
     * 加上方法与用户维度，避免不同接口、不同用户共用同一个计数槽而互相误伤
     */
    private String buildKey(Limiter limiter, Method method, Object[] args) {
        String key = getKey(limiter.key(), args);
        String methodKey = method.getDeclaringClass().getSimpleName() + "." + method.getName();
        return key + ":" + methodKey + ":" + currentUserKey();
    }

    private String currentUserKey() {
        try {
            UserAuthentication user = UserUtil.getCurrentUser();
            if (user != null && user.getId() != null) {
                return String.valueOf(user.getId());
            }
        } catch (Exception e) {
            // 未登录或上下文类型非 UserAuthentication，按匿名处理
            log.debug("[LimitMethodInterceptor#currentUserKey] 获取当前用户失败,{}", e.getMessage());
        }
        return "anon";
    }

    private String getKey(String keyExpress, Object[] args) {
        for (int i = 0; i < args.length; i++) {
            if (args[i] != null) {
                keyExpress = keyExpress.replace("{" + i + "}", args[i].toString());
            }
        }
        return keyExpress;
    }

}
