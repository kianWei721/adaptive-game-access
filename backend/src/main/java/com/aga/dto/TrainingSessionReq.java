package com.aga.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 训练会话保存请求
 */
@Data
public class TrainingSessionReq {

    @NotNull(message = "用户ID不能为空")
    private Long userId;

    @NotBlank(message = "训练类型不能为空")
    private String sessionType;

    @NotNull(message = "持续时间不能为空")
    private Long durationMs;

    private BigDecimal hitRate;
    private BigDecimal avgClickOffset;
    private Integer avgReactionTimeMs;
    private Integer overshootCount;
    private BigDecimal tremorScore;
    private BigDecimal fatigueScore;
    private Integer totalShots;
    private Integer totalHits;
    private String rawData;
}
