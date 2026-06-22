package com.bank.hr.service;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class LivePerformanceStatusService {
    private static final String STATUS_KEY = "kafka:performance-live:producer-status";

    private final RedisTemplate<String, Object> redisTemplate;

    public LivePerformanceStatusService(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> producerStatus() {
        Object cached = redisTemplate.opsForValue().get(STATUS_KEY);
        if (cached instanceof Map) {
            return (Map<String, Object>) cached;
        }
        Map<String, Object> status = new LinkedHashMap<String, Object>();
        status.put("status", "unknown");
        return status;
    }
}
