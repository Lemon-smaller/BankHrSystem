package com.bank.hr.service;

import com.bank.hr.dto.HrKafkaEvent;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
public class KafkaEventConsumer {
    private static final String RECENT_EVENT_KEY = "kafka:events:recent";

    private final RedisTemplate<String, Object> redisTemplate;

    public KafkaEventConsumer(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @KafkaListener(topics = "${spring.kafka.topic.bank-hr:bank_hr_events}", containerFactory = "hrKafkaListenerContainerFactory")
    public void onMessage(HrKafkaEvent event) {
        redisTemplate.opsForList().leftPush(RECENT_EVENT_KEY, event);
        redisTemplate.opsForList().trim(RECENT_EVENT_KEY, 0, 199);
        redisTemplate.opsForValue().increment("kafka:event:count:" + event.getEventType());
        redisTemplate.expire(RECENT_EVENT_KEY, Duration.ofDays(7));
    }
}
