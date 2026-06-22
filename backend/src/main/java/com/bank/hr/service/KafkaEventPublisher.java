package com.bank.hr.service;

import com.bank.hr.config.KafkaConfig;
import com.bank.hr.dto.HrKafkaEvent;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Service
public class KafkaEventPublisher {
    private final KafkaTemplate<String, HrKafkaEvent> kafkaTemplate;

    public KafkaEventPublisher(KafkaTemplate<String, HrKafkaEvent> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publish(String eventType, String employeeId, String operatorId, Map<String, Object> payload) {
        HrKafkaEvent event = new HrKafkaEvent();
        event.setEventId(UUID.randomUUID().toString());
        event.setEventType(eventType);
        event.setEmployeeId(employeeId);
        event.setOperatorId(operatorId);
        event.setEventTime(LocalDateTime.now());
        event.setPayload(payload);
        kafkaTemplate.send(KafkaConfig.BANK_HR_TOPIC, employeeId == null ? eventType : employeeId, event);
    }
}
