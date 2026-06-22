package com.bank.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.bank.hr.entity.Attendance;
import com.bank.hr.mapper.AttendanceMapper;
import org.apache.flink.api.common.functions.MapFunction;
import org.apache.flink.api.java.DataSet;
import org.apache.flink.api.java.ExecutionEnvironment;
import org.apache.flink.api.java.tuple.Tuple2;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class FlinkAnalysisService {
    private final AttendanceMapper attendanceMapper;
    private final RedisTemplate<String, Object> redisTemplate;

    public FlinkAnalysisService(AttendanceMapper attendanceMapper, RedisTemplate<String, Object> redisTemplate) {
        this.attendanceMapper = attendanceMapper;
        this.redisTemplate = redisTemplate;
    }

    public Map<String, Object> runOnce() {
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        try {
            List<Attendance> records = attendanceMapper.selectList(new LambdaQueryWrapper<Attendance>()
                    .ge(Attendance::getAttendanceDate, LocalDate.now().minusDays(30))
                    .orderByDesc(Attendance::getAttendanceDate));

            ExecutionEnvironment env = ExecutionEnvironment.createCollectionsEnvironment();
            DataSet<Tuple2<String, Integer>> statusStats = env.fromCollection(records)
                    .map(new AttendanceStatusMapFunction())
                    .groupBy(0)
                    .sum(1);

            List<Tuple2<String, Integer>> flinkResult = statusStats.collect();
            List<Map<String, Object>> statusRows = new ArrayList<Map<String, Object>>();
            for (Tuple2<String, Integer> item : flinkResult) {
                Map<String, Object> row = new LinkedHashMap<String, Object>();
                row.put("status", item.f0);
                row.put("count", item.f1);
                statusRows.add(row);
            }

            result.put("status", "submitted");
            result.put("mode", "flink-local-analysis");
            result.put("message", "Flink analysis completed. Kafka events are being consumed into Redis.");
            result.put("time", LocalDateTime.now());
            result.put("attendanceStatusStats", statusRows);
            result.put("recentKafkaEventCount", redisTemplate.opsForList().size("kafka:events:recent"));
            return result;
        } catch (Exception ex) {
            result.put("status", "failed");
            result.put("mode", "flink-local-analysis");
            result.put("message", ex.getMessage());
            result.put("time", LocalDateTime.now());
            return result;
        }
    }

    public static class AttendanceStatusMapFunction implements MapFunction<Attendance, Tuple2<String, Integer>> {
        @Override
        public Tuple2<String, Integer> map(Attendance record) {
            return new Tuple2<String, Integer>(record.getStatus() == null ? "UNKNOWN" : record.getStatus(), 1);
        }
    }
}
