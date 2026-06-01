package com.aga.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 训练统计响应
 */
@Data
public class TrainingStatisticsResp {

    private Integer totalSessions;
    private BigDecimal avgHitRate;
    private Integer avgReactionTimeMs;
    private Long totalTrainingTimeMs;
}
