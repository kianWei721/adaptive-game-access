package com.aga.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 训练会话实体
 */
@Data
@TableName("aga_training_session")
public class TrainingSession {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    /** 训练类型：static_click, moving_click, tracking, reaction */
    private String sessionType;

    /** 持续时间（毫秒） */
    private Long durationMs;

    /** 命中率 0-1 */
    private BigDecimal hitRate;

    /** 平均点击偏移（像素） */
    private BigDecimal avgClickOffset;

    /** 平均反应时间（毫秒） */
    private Integer avgReactionTimeMs;

    /** 过冲次数 */
    private Integer overshootCount;

    /** 抖动评分 0-100 */
    private BigDecimal tremorScore;

    /** 疲劳评分 0-100 */
    private BigDecimal fatigueScore;

    /** 总射击次数 */
    private Integer totalShots;

    /** 命中次数 */
    private Integer totalHits;

    /** 原始鼠标轨迹 JSON 数据 */
    private String rawData;

    @TableLogic
    private Integer deleted;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
