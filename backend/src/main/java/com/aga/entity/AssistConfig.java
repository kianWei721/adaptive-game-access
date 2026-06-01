package com.aga.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 辅助配置实体
 */
@Data
@TableName("aga_assist_config")
public class AssistConfig {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    /** 配置名称 */
    private String configName;

    /** 鼠标平滑度 */
    private BigDecimal mouseSmoothing;

    /** 精准瞄准减速 */
    private BigDecimal fineAimSlowdown;

    /** 抖动过滤 */
    private BigDecimal tremorFilter;

    /** 过冲阻尼 */
    private BigDecimal overshootDamping;

    /** 点击防抖延迟（毫秒） */
    private Integer clickDebounceMs;

    /** ADS 切换模式 */
    private Boolean adsToggle;

    /** 冲刺切换模式 */
    private Boolean sprintToggle;

    /** 蹲伏切换模式 */
    private Boolean crouchToggle;

    /** 是否启用 */
    private Boolean enabled;

    /** 来源：manual / recommended */
    private String source;

    @TableLogic
    private Integer deleted;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
