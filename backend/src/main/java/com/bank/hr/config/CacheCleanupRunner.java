package com.bank.hr.config;

import com.bank.hr.service.RedisCacheService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class CacheCleanupRunner implements CommandLineRunner {
    private final RedisCacheService cacheService;

    public CacheCleanupRunner(RedisCacheService cacheService) {
        this.cacheService = cacheService;
    }

    @Override
    public void run(String... args) {
        cacheService.evictByPrefix("employee:");
        cacheService.evictByPrefix("attendance:");
        cacheService.evictByPrefix("dashboard:");
        cacheService.evictByPrefix("performance:");
        cacheService.evictByPrefix("training:");
        cacheService.evictByPrefix("alert:");
    }
}
