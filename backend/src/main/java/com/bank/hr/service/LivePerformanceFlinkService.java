package com.bank.hr.service;

import com.bank.hr.config.KafkaConfig;
import com.bank.hr.dto.LivePerformanceEvent;
import com.bank.hr.dto.LivePerformanceSnapshot;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.flink.api.java.DataSet;
import org.apache.flink.api.java.ExecutionEnvironment;
import org.apache.flink.api.java.tuple.Tuple2;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class LivePerformanceFlinkService {
    private static final String SNAPSHOT_KEY = "dashboard:live-performance:snapshot";
    private static final String EVENTS_KEY = "dashboard:live-performance:events";
    private static final String TOTAL_COUNT_KEY = "dashboard:live-performance:total-count";
    private static final int WINDOW_EVENT_LIMIT = 100;

    private final ObjectMapper objectMapper;
    private final RedisTemplate<String, Object> redisTemplate;
    private final NotificationService notificationService;

    public LivePerformanceFlinkService(ObjectMapper objectMapper,
                                       RedisTemplate<String, Object> redisTemplate,
                                       NotificationService notificationService) {
        this.objectMapper = objectMapper;
        this.redisTemplate = redisTemplate;
        this.notificationService = notificationService;
    }

    @KafkaListener(topics = KafkaConfig.PERFORMANCE_LIVE_TOPIC, containerFactory = "stringKafkaListenerContainerFactory")
    public void onLivePerformanceEvent(String raw) {
        try {
            LivePerformanceEvent event = objectMapper.readValue(raw, LivePerformanceEvent.class);
            notificationService.notifyAdminPerformanceEventReceived(event);
            redisTemplate.opsForList().leftPush(EVENTS_KEY, event);
            redisTemplate.opsForList().trim(EVENTS_KEY, 0, 199);
            redisTemplate.expire(EVENTS_KEY, Duration.ofHours(6));
            redisTemplate.opsForValue().increment(TOTAL_COUNT_KEY);
            redisTemplate.expire(TOTAL_COUNT_KEY, Duration.ofHours(6));
            LivePerformanceSnapshot snapshot = buildSnapshot(recentEvents());
            redisTemplate.opsForValue().set(SNAPSHOT_KEY, snapshot, Duration.ofHours(6));
            notificationService.notifyAdminPerformanceStreamUpdated(snapshot);
        } catch (Exception ignored) {
        }
    }

    public LivePerformanceSnapshot currentSnapshot() {
        Object cached = redisTemplate.opsForValue().get(SNAPSHOT_KEY);
        if (cached instanceof LivePerformanceSnapshot) {
            return (LivePerformanceSnapshot) cached;
        }
        if (cached instanceof Map) {
            return objectMapper.convertValue(cached, LivePerformanceSnapshot.class);
        }
        LivePerformanceSnapshot snapshot = new LivePerformanceSnapshot();
        snapshot.setStreamName("Operating Pulse");
        snapshot.setStatus("waiting");
        snapshot.setTopic(KafkaConfig.PERFORMANCE_LIVE_TOPIC);
        snapshot.setWindowLabel("最近100条事件");
        snapshot.setLastEventTime(LocalDateTime.now());
        snapshot.setTotalEvents(0L);
        snapshot.setTotalSales(0D);
        snapshot.setAverageKpi(0D);
        snapshot.setRiskEvents(0L);
        snapshot.setTopCloser("--");
        snapshot.setTopCloserSales(0D);
        snapshot.setTrend(new ArrayList<Map<String, Object>>());
        snapshot.setLeaderboard(new ArrayList<Map<String, Object>>());
        snapshot.setLatestEvents(new ArrayList<Map<String, Object>>());
        return snapshot;
    }

    @SuppressWarnings("unchecked")
    private List<LivePerformanceEvent> recentEvents() {
        List<Object> rows = redisTemplate.opsForList().range(EVENTS_KEY, 0, WINDOW_EVENT_LIMIT - 1);
        List<LivePerformanceEvent> events = new ArrayList<LivePerformanceEvent>();
        if (rows == null) {
            return events;
        }
        for (Object row : rows) {
            if (row instanceof LivePerformanceEvent) {
                events.add((LivePerformanceEvent) row);
                continue;
            }
            if (row instanceof Map) {
                events.add(objectMapper.convertValue(row, LivePerformanceEvent.class));
            }
        }
        events.sort(new Comparator<LivePerformanceEvent>() {
            @Override
            public int compare(LivePerformanceEvent left, LivePerformanceEvent right) {
                return left.getEventTime().compareTo(right.getEventTime());
            }
        });
        return events;
    }

    private LivePerformanceSnapshot buildSnapshot(List<LivePerformanceEvent> events) throws Exception {
        LivePerformanceSnapshot snapshot = new LivePerformanceSnapshot();
        snapshot.setStreamName("Operating Pulse");
        snapshot.setStatus(events.isEmpty() ? "waiting" : "streaming");
        snapshot.setTopic(KafkaConfig.PERFORMANCE_LIVE_TOPIC);
        snapshot.setWindowLabel("最近100条事件");
        snapshot.setLastEventTime(events.isEmpty() ? LocalDateTime.now() : events.get(events.size() - 1).getEventTime());
        Number totalCount = (Number) redisTemplate.opsForValue().get(TOTAL_COUNT_KEY);
        snapshot.setTotalEvents(totalCount == null ? (long) events.size() : totalCount.longValue());

        ExecutionEnvironment env = ExecutionEnvironment.createCollectionsEnvironment();
        DataSet<Tuple2<String, Double>> salesSet = env.fromCollection(events)
                .map(event -> new Tuple2<String, Double>(event.getEmployeeId() + "|" + event.getEmployeeName() + "|" + event.getDepartment(), safeDouble(event.getSalesAmount())))
                .returns(org.apache.flink.api.java.typeutils.TypeExtractor.getForObject(new Tuple2<String, Double>("", 0D)))
                .groupBy(0)
                .sum(1);

        List<Tuple2<String, Double>> salesByEmployee = salesSet.collect();
        salesByEmployee.sort(new Comparator<Tuple2<String, Double>>() {
            @Override
            public int compare(Tuple2<String, Double> left, Tuple2<String, Double> right) {
                return Double.compare(right.f1, left.f1);
            }
        });

        double totalSales = 0D;
        double totalKpi = 0D;
        long riskEvents = 0L;
        List<Map<String, Object>> latestEvents = new ArrayList<Map<String, Object>>();
        List<Map<String, Object>> leaderboard = new ArrayList<Map<String, Object>>();
        List<Map<String, Object>> trend = new ArrayList<Map<String, Object>>();
        Map<String, Integer> kpiSum = new LinkedHashMap<String, Integer>();
        Map<String, Integer> eventCount = new LinkedHashMap<String, Integer>();

        for (LivePerformanceEvent event : events) {
            totalSales += safeDouble(event.getSalesAmount());
            totalKpi += safeDouble(event.getKpiScore());
            if (safeInt(event.getComplaintCount()) > 0) {
                riskEvents++;
            }
            String key = event.getEmployeeId() + "|" + event.getEmployeeName() + "|" + event.getDepartment();
            kpiSum.put(key, kpiSum.containsKey(key) ? kpiSum.get(key) + safeInt(event.getKpiScore()) : safeInt(event.getKpiScore()));
            eventCount.put(key, eventCount.containsKey(key) ? eventCount.get(key) + 1 : 1);

            Map<String, Object> point = new LinkedHashMap<String, Object>();
            point.put("label", event.getEventTime().format(DateTimeFormatter.ofPattern("HH:mm:ss")));
            point.put("sales", round(safeDouble(event.getSalesAmount())));
            point.put("avgKpi", safeDouble(event.getKpiScore()));
            trend.add(point);
        }

        List<LivePerformanceEvent> descEvents = new ArrayList<LivePerformanceEvent>(events);
        descEvents.sort(new Comparator<LivePerformanceEvent>() {
            @Override
            public int compare(LivePerformanceEvent left, LivePerformanceEvent right) {
                return right.getEventTime().compareTo(left.getEventTime());
            }
        });
        for (int i = 0; i < descEvents.size() && i < 6; i++) {
            LivePerformanceEvent event = descEvents.get(i);
            Map<String, Object> row = new LinkedHashMap<String, Object>();
            row.put("employeeName", event.getEmployeeName());
            row.put("department", event.getDepartment());
            row.put("salesAmount", round(safeDouble(event.getSalesAmount())));
            row.put("kpiScore", safeInt(event.getKpiScore()));
            row.put("eventTime", event.getEventTime());
            latestEvents.add(row);
        }

        for (int i = 0; i < salesByEmployee.size() && i < 6; i++) {
            Tuple2<String, Double> item = salesByEmployee.get(i);
            String[] parts = item.f0.split("\\|", 3);
            Map<String, Object> row = new LinkedHashMap<String, Object>();
            row.put("employeeId", parts[0]);
            row.put("employeeName", parts[1]);
            row.put("department", parts.length > 2 ? parts[2] : "");
            row.put("salesAmount", round(item.f1));
            row.put("avgKpi", round((double) kpiSum.get(item.f0) / Math.max(eventCount.get(item.f0), 1)));
            leaderboard.add(row);
        }

        snapshot.setTotalSales(round(totalSales));
        snapshot.setAverageKpi(events.isEmpty() ? 0D : round(totalKpi / events.size()));
        snapshot.setRiskEvents(riskEvents);
        snapshot.setTopCloser(leaderboard.isEmpty() ? "--" : String.valueOf(leaderboard.get(0).get("employeeName")));
        snapshot.setTopCloserSales(leaderboard.isEmpty() ? 0D : safeDouble((Number) leaderboard.get(0).get("salesAmount")));
        snapshot.setTrend(trend);
        snapshot.setLeaderboard(leaderboard);
        snapshot.setLatestEvents(latestEvents);
        return snapshot;
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private double safeDouble(Number number) {
        return number == null ? 0D : number.doubleValue();
    }

    private int safeInt(Number number) {
        return number == null ? 0 : number.intValue();
    }
}
