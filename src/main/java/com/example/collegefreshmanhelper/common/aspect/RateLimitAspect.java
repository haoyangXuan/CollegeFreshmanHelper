package com.example.collegefreshmanhelper.common.aspect;

import com.example.collegefreshmanhelper.common.annotation.RateLimit;
import com.example.collegefreshmanhelper.common.enums.RateLimitTarget;
import com.example.collegefreshmanhelper.common.exception.BusinessException;
import com.example.collegefreshmanhelper.common.service.RateLimitService;
import com.example.collegefreshmanhelper.common.util.ClientIpUtil;
import com.example.collegefreshmanhelper.common.util.LoginUserContext;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Aspect
@Component
@RequiredArgsConstructor
public class RateLimitAspect {

    private final RateLimitService rateLimitService;

    @Around("@annotation(rateLimit)")
    public Object around(ProceedingJoinPoint joinPoint, RateLimit rateLimit) throws Throwable {
        HttpServletRequest request = currentRequest();
        String limitKey = buildLimitKey(rateLimit, request);
        boolean allowed = rateLimitService.tryAcquire(limitKey, rateLimit.maxRequests(), rateLimit.windowSeconds());
        if (!allowed) {
            throw new BusinessException(rateLimit.message());
        }
        return joinPoint.proceed();
    }

    private String buildLimitKey(RateLimit rateLimit, HttpServletRequest request) {
        RateLimitTarget resolvedTarget = resolveTarget(rateLimit.target());
        if (resolvedTarget == RateLimitTarget.USER) {
            Long userId = LoginUserContext.getCurrentUserIdOrNull();
            if (userId == null) {
                throw new BusinessException("请先登录");
            }
            return "rate_limit:" + rateLimit.key() + ":user:" + userId;
        }
        String clientIp = ClientIpUtil.resolveClientIp(request);
        return "rate_limit:" + rateLimit.key() + ":ip:" + clientIp;
    }

    private RateLimitTarget resolveTarget(RateLimitTarget configuredTarget) {
        if (configuredTarget == RateLimitTarget.AUTO) {
            return LoginUserContext.getCurrentUserIdOrNull() != null ? RateLimitTarget.USER : RateLimitTarget.IP;
        }
        return configuredTarget;
    }

    private HttpServletRequest currentRequest() {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            throw new IllegalStateException("当前请求上下文不存在");
        }
        return attributes.getRequest();
    }
}
