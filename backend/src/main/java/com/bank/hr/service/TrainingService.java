package com.bank.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.bank.hr.dto.ChartDataVO;
import com.bank.hr.dto.PageQueryDTO;
import com.bank.hr.dto.TrainingFormDTO;
import com.bank.hr.entity.Training;
import com.bank.hr.mapper.TrainingMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class TrainingService {
    private static final Duration PAGE_CACHE_TTL = Duration.ofMinutes(10);
    private static final Duration QUERY_CACHE_TTL = Duration.ofMinutes(15);

    private final TrainingMapper trainingMapper;
    private final RedisCacheService cacheService;

    public TrainingService(TrainingMapper trainingMapper, RedisCacheService cacheService) {
        this.trainingMapper = trainingMapper;
        this.cacheService = cacheService;
    }

    public Page<Training> page(PageQueryDTO query) {
        final String key = "training:page:" + safePage(query.getPage()) + ":" + safeSize(query.getSize())
                + ":" + value(query.getKeyword()) + ":" + value(query.getStatus());
        return cacheService.getOrLoad(key, PAGE_CACHE_TTL, () -> {
            Page<Training> page = new Page<Training>(safePage(query.getPage()), safeSize(query.getSize()));
            LambdaQueryWrapper<Training> wrapper = new LambdaQueryWrapper<Training>()
                    .eq(StringUtils.hasText(query.getKeyword()), Training::getEmployeeId, query.getKeyword())
                    .like(StringUtils.hasText(query.getStatus()), Training::getTrainingType, query.getStatus())
                    .orderByDesc(Training::getTrainingDate);
            return trainingMapper.selectPage(page, wrapper);
        });
    }

    public List<Training> myRecords(String employeeId) {
        return cacheService.getOrLoad("training:my:" + employeeId, QUERY_CACHE_TTL, () ->
                trainingMapper.selectList(new LambdaQueryWrapper<Training>()
                        .eq(Training::getEmployeeId, employeeId)
                        .orderByDesc(Training::getTrainingDate)));
    }

    @Transactional(rollbackFor = Exception.class)
    public Training save(TrainingFormDTO dto) {
        Training training = new Training();
        training.setId(dto.getId());
        training.setEmployeeId(dto.getEmployeeId());
        training.setTrainingName(dto.getTrainingName());
        training.setTrainingDate(dto.getTrainingDate());
        training.setTrainingScore(dto.getTrainingScore());
        training.setTrainingType(dto.getTrainingType());
        if (training.getId() == null) {
            trainingMapper.insert(training);
        } else {
            trainingMapper.updateById(training);
        }
        evictTrainingCaches(training.getEmployeeId());
        return training;
    }

    public void delete(Long id) {
        Training training = trainingMapper.selectById(id);
        trainingMapper.deleteById(id);
        if (training != null) {
            evictTrainingCaches(training.getEmployeeId());
        }
    }

    public List<ChartDataVO> typeStats() {
        return cacheService.getOrLoad("training:type-stats", QUERY_CACHE_TTL, () -> {
            List<Training> records = trainingMapper.selectList(new LambdaQueryWrapper<Training>());
            Map<String, BigDecimal> stats = new LinkedHashMap<String, BigDecimal>();
            for (Training record : records) {
                String type = record.getTrainingType() == null ? "未分类" : record.getTrainingType();
                stats.put(type, stats.containsKey(type) ? stats.get(type).add(BigDecimal.ONE) : BigDecimal.ONE);
            }
            List<ChartDataVO> result = new ArrayList<ChartDataVO>();
            for (Map.Entry<String, BigDecimal> entry : stats.entrySet()) {
                result.add(new ChartDataVO(entry.getKey(), entry.getValue()));
            }
            return result;
        });
    }

    private long safePage(Integer page) {
        return page == null || page < 1 ? 1 : page;
    }

    private long safeSize(Integer size) {
        return size == null || size < 1 ? 10 : Math.min(size, 100);
    }

    private void evictTrainingCaches(String employeeId) {
        cacheService.evictByPrefix("training:page:");
        cacheService.evict("training:my:" + employeeId, "training:type-stats");
        cacheService.evictByPrefix("dashboard:");
    }

    private String value(String text) {
        return StringUtils.hasText(text) ? text : "_";
    }
}
