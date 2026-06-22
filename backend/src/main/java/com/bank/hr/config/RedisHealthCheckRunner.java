package com.bank.hr.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.stereotype.Component;

@Component
public class RedisHealthCheckRunner implements CommandLineRunner {
    private final RedisConnectionFactory redisConnectionFactory;

    public RedisHealthCheckRunner(RedisConnectionFactory redisConnectionFactory) {
        this.redisConnectionFactory = redisConnectionFactory;
    }

    @Override
    public void run(String... args) {
        try (RedisConnection connection = redisConnectionFactory.getConnection()) {
            String pong = connection.ping();
            if (!"PONG".equalsIgnoreCase(pong)) {
                throw new IllegalStateException("Redis ping failed");
            }
        } catch (Exception ex) {
            throw new IllegalStateException("Redis 未连接成功，系统禁止在无缓存状态下启动。请先启动并配置正确的 Redis。", ex);
        }
    }
}
