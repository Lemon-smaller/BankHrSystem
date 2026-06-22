package com.bank.hr.service;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

@Service
public class RedisCacheService {
    private final RedisTemplate<String, Object> redisTemplate;

    public RedisCacheService(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @SuppressWarnings("unchecked")
    public <T> T getOrLoad(String key, Duration ttl, Supplier<T> loader) {
        Object cached = redisTemplate.opsForValue().get(key);
        if (cached != null) {
            return (T) cached;
        }

        T value = loader.get();
        if (value == null) {
            return null;
        }
        redisTemplate.opsForValue().set(key, value, ttl.toMillis(), TimeUnit.MILLISECONDS);
        return value;
    }

    /**
     * 带显式类型参数的缓存加载，解决泛型擦除导致的 Number 子类型不匹配问题。
     * 当 Redis Jackson DefaultTyping 将小整数反序列化为 Integer 而期望 Long 时，
     * 通过 Number 接口做安全转换。
     */
    @SuppressWarnings("unchecked")
    public <T> T getOrLoad(String key, Duration ttl, Supplier<T> loader, Class<T> type) {
        Object cached = redisTemplate.opsForValue().get(key);
        if (cached != null) {
            if (type.isInstance(cached)) {
                return type.cast(cached);
            }
            if (cached instanceof Number && Number.class.isAssignableFrom(type)) {
                return convertNumber((Number) cached, type);
            }
            // 类型完全不匹配，清除缓存重新加载
            redisTemplate.delete(key);
        }

        T value = loader.get();
        if (value == null) {
            return null;
        }
        redisTemplate.opsForValue().set(key, value, ttl.toMillis(), TimeUnit.MILLISECONDS);
        return value;
    }

    @SuppressWarnings("unchecked")
    private static <T> T convertNumber(Number n, Class<T> type) {
        if (type == Long.class) {
            return (T) Long.valueOf(n.longValue());
        }
        if (type == Integer.class) {
            return (T) Integer.valueOf(n.intValue());
        }
        if (type == Double.class) {
            return (T) Double.valueOf(n.doubleValue());
        }
        if (type == Float.class) {
            return (T) Float.valueOf(n.floatValue());
        }
        throw new ClassCastException("Cannot convert " + n.getClass().getName() + " to " + type.getName());
    }

    public void evict(String... keys) {
        for (String key : keys) {
            if (key == null) continue;
            redisTemplate.delete(key);
        }
    }

    public void evictByPrefix(String prefix) {
        Set<String> keys = redisTemplate.keys(prefix + "*");
        if (keys != null && !keys.isEmpty()) {
            redisTemplate.delete(keys);
        }
    }
}
