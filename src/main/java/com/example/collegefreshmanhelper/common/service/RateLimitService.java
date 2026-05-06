package com.example.collegefreshmanhelper.common.service;

public interface RateLimitService {

    boolean tryAcquire(String key, int maxRequests, int windowSeconds);
}
