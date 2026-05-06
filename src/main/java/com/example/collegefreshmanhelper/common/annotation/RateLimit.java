package com.example.collegefreshmanhelper.common.annotation;

import com.example.collegefreshmanhelper.common.enums.RateLimitTarget;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RateLimit {

    /**
     * 业务唯一标识，用于区分不同接口的限流桶。
     */
    String key();

    /**
     * 限流窗口，单位秒。
     */
    int windowSeconds();

    /**
     * 窗口内最大请求次数。
     */
    int maxRequests();

    /**
     * 限流维度：IP、用户或自动模式。
     */
    RateLimitTarget target() default RateLimitTarget.AUTO;

    /**
     * 超限提示。
     */
    String message() default "操作过于频繁，请稍后再试";
}
