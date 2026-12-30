package com.api.identity.shared.ratelimit;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
@Slf4j
@RequiredArgsConstructor
public class RateLimiterService {

    private final StringRedisTemplate redisTemplate;

    public boolean tryAcquire(String key, int maxRequests, Duration window) {
        try {
            Long count = redisTemplate.opsForValue().increment(key);
            if (count == null) {
                log.warn("Rate limiter: Redis no respondió para la key '{}', dejando pasar sin límite", key);
                return true;
            }
            if (count == 1L) {
                redisTemplate.expire(key, window);
            }
            return count <= maxRequests;
        } catch (RuntimeException e) {
            log.warn("Rate limiter: error consultando Redis para la key '{}', dejando pasar sin límite", key, e);
            return true;
        }
    }
}
