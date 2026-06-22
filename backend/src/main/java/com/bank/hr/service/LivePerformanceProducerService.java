package com.bank.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.bank.hr.config.KafkaConfig;
import com.bank.hr.dto.LivePerformanceEvent;
import com.bank.hr.entity.Employee;
import com.bank.hr.mapper.EmployeeMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.util.concurrent.ListenableFuture;
import org.springframework.util.concurrent.ListenableFutureCallback;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

@Service
public class LivePerformanceProducerService {
    private static final String STATUS_KEY = "kafka:performance-live:producer-status";
    private static final String ENABLED_KEY = "kafka:performance-live:enabled";

    private final EmployeeMapper employeeMapper;
    private final KafkaTemplate<String, String> stringKafkaTemplate;
    private final ObjectMapper objectMapper;
    private final RedisTemplate<String, Object> redisTemplate;
    private final Random random = new Random();

    public LivePerformanceProducerService(EmployeeMapper employeeMapper,
                                         KafkaTemplate<String, String> stringKafkaTemplate,
                                         ObjectMapper objectMapper,
                                         RedisTemplate<String, Object> redisTemplate) {
        this.employeeMapper = employeeMapper;
        this.stringKafkaTemplate = stringKafkaTemplate;
        this.objectMapper = objectMapper;
        this.redisTemplate = redisTemplate;
    }

    @Scheduled(initialDelay = 2000, fixedDelay = 5000)
    public void produceLivePerformanceEvent() {
        if (!isEnabled()) {
            saveDisabledStatus();
            return;
        }
        Employee employee = randomEmployee();
        LivePerformanceEvent event = new LivePerformanceEvent();
        event.setEmployeeId(employee.getEmployeeId());
        event.setEmployeeName(employee.getName());
        event.setDepartment(employee.getDepartment());
        event.setKpiScore(78 + random.nextInt(21));
        event.setSalesAmount(12000 + random.nextInt(90000) + random.nextDouble() * 1000);
        event.setComplaintCount(random.nextInt(5) == 0 ? 1 + random.nextInt(2) : 0);
        event.setDealCount(1 + random.nextInt(8));
        event.setEventTime(LocalDateTime.now());
        try {
            String payload = objectMapper.writeValueAsString(event);
            ListenableFuture<SendResult<String, String>> future =
                    stringKafkaTemplate.send(KafkaConfig.PERFORMANCE_LIVE_TOPIC, event.getEmployeeId(), payload);
            stringKafkaTemplate.flush();
            future.addCallback(new ListenableFutureCallback<SendResult<String, String>>() {
                @Override
                public void onFailure(Throwable ex) {
                    saveStatus("failed", event, ex.getMessage(), null);
                }

                @Override
                public void onSuccess(SendResult<String, String> result) {
                    Long offset = result == null ? null : result.getRecordMetadata().offset();
                    saveStatus("sent", event, null, offset);
                }
            });
        } catch (JsonProcessingException ex) {
            saveStatus("serialization-failed", event, ex.getMessage(), null);
        }
    }

    public boolean isEnabled() {
        Object value = redisTemplate.opsForValue().get(ENABLED_KEY);
        if (value == null) {
            return true;
        }
        if (value instanceof Boolean) {
            return (Boolean) value;
        }
        return Boolean.parseBoolean(String.valueOf(value));
    }

    public Map<String, Object> updateEnabled(boolean enabled) {
        redisTemplate.opsForValue().set(ENABLED_KEY, enabled);
        if (!enabled) {
            saveDisabledStatus();
        }
        return currentStatus();
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> currentStatus() {
        Object cached = redisTemplate.opsForValue().get(STATUS_KEY);
        Map<String, Object> status = new LinkedHashMap<String, Object>();
        if (cached instanceof Map) {
            status.putAll((Map<String, Object>) cached);
        }
        status.put("enabled", isEnabled());
        status.put("topic", KafkaConfig.PERFORMANCE_LIVE_TOPIC);
        return status;
    }

    private Employee randomEmployee() {
        List<Employee> employees = employeeMapper.selectList(new LambdaQueryWrapper<Employee>()
                .eq(Employee::getStatus, 1)
                .last("limit 60"));
        if (!employees.isEmpty()) {
            return employees.get(random.nextInt(employees.size()));
        }
        List<String> departments = Arrays.asList("Retail Banking", "Wealth", "Risk", "Corporate", "Operations");
        Employee fallback = new Employee();
        fallback.setEmployeeId("SIM-" + (1000 + random.nextInt(9000)));
        fallback.setName("Stream Agent " + (1 + random.nextInt(9)));
        fallback.setDepartment(departments.get(random.nextInt(departments.size())));
        return fallback;
    }

    private void saveStatus(String status, LivePerformanceEvent event, String error, Long offset) {
        Map<String, Object> payload = new LinkedHashMap<String, Object>();
        payload.put("status", status);
        payload.put("enabled", isEnabled());
        payload.put("topic", KafkaConfig.PERFORMANCE_LIVE_TOPIC);
        payload.put("employeeId", event.getEmployeeId());
        payload.put("employeeName", event.getEmployeeName());
        payload.put("department", event.getDepartment());
        payload.put("salesAmount", event.getSalesAmount());
        payload.put("eventTime", event.getEventTime());
        payload.put("offset", offset);
        payload.put("error", error);
        payload.put("updatedAt", LocalDateTime.now());
        redisTemplate.opsForValue().set(STATUS_KEY, payload);
    }

    private void saveDisabledStatus() {
        Map<String, Object> payload = new LinkedHashMap<String, Object>();
        payload.put("status", "disabled");
        payload.put("enabled", false);
        payload.put("topic", KafkaConfig.PERFORMANCE_LIVE_TOPIC);
        payload.put("updatedAt", LocalDateTime.now());
        redisTemplate.opsForValue().set(STATUS_KEY, payload);
    }
}
