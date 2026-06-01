package com.aga.service.impl;

import com.aga.common.PageResult;
import com.aga.dto.TrainingStatisticsResp;
import com.aga.entity.TrainingSession;
import com.aga.mapper.TrainingSessionMapper;
import com.aga.service.TrainingSessionService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class TrainingSessionServiceImpl extends ServiceImpl<TrainingSessionMapper, TrainingSession>
        implements TrainingSessionService {

    @Override
    public PageResult<TrainingSession> pageByUserId(Long userId, Integer pageNum, Integer pageSize) {
        Page<TrainingSession> page = page(
                new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<TrainingSession>()
                        .eq(TrainingSession::getUserId, userId)
                        .orderByDesc(TrainingSession::getCreateTime)
        );
        return new PageResult<>(page.getRecords(), page.getTotal());
    }

    @Override
    public TrainingStatisticsResp getStatistics(Long userId) {
        List<TrainingSession> sessions = list(
                new LambdaQueryWrapper<TrainingSession>()
                        .eq(TrainingSession::getUserId, userId)
        );

        TrainingStatisticsResp resp = new TrainingStatisticsResp();
        resp.setTotalSessions(sessions.size());

        if (sessions.isEmpty()) {
            resp.setAvgHitRate(BigDecimal.ZERO);
            resp.setAvgReactionTimeMs(0);
            resp.setTotalTrainingTimeMs(0L);
            return resp;
        }

        // 计算平均命中率
        BigDecimal totalHitRate = sessions.stream()
                .map(s -> s.getHitRate() != null ? s.getHitRate() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        resp.setAvgHitRate(totalHitRate.divide(BigDecimal.valueOf(sessions.size()), 4, RoundingMode.HALF_UP));

        // 计算平均反应时间
        int totalReaction = sessions.stream()
                .mapToInt(s -> s.getAvgReactionTimeMs() != null ? s.getAvgReactionTimeMs() : 0)
                .sum();
        resp.setAvgReactionTimeMs(totalReaction / sessions.size());

        // 计算总训练时长
        long totalTime = sessions.stream()
                .mapToLong(s -> s.getDurationMs() != null ? s.getDurationMs() : 0L)
                .sum();
        resp.setTotalTrainingTimeMs(totalTime);

        return resp;
    }
}
