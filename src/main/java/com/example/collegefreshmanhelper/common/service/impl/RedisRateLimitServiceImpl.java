package com.example.collegefreshmanhelper.common.service.impl;

import com.example.collegefreshmanhelper.common.service.RateLimitService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class RedisRateLimitServiceImpl implements RateLimitService {

    private static final DefaultRedisScript<Long> RATE_LIMIT_SCRIPT = new DefaultRedisScript<>(
            """
            local current = redis.call('INCR', KEYS[1])
            if current == 1 then
                redis.call('EXPIRE', KEYS[1], ARGV[2])
            end
            if current > tonumber(ARGV[1]) then
                return 0
            end
            return 1
            """,
            Long.class
    );

    private final StringRedisTemplate stringRedisTemplate;

    @Override
    public boolean tryAcquire(String key, int maxRequests, int windowSeconds) {
        Long result = stringRedisTemplate.execute(
                RATE_LIMIT_SCRIPT,
                List.of(key),
                String.valueOf(maxRequests),
                String.valueOf(windowSeconds)
        );
        return Long.valueOf(1L).equals(result);
    }
}
