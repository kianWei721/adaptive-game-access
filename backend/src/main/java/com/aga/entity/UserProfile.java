package com.aga.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 用户能力画像实体
 */
@Data
@TableName("aga_user_profile")
public class UserProfile {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    /** 手抖评分 0-100 */
    private BigDecimal tremorScore;

    /** 过冲次数 */
    private Integer overshootCount;

    /** 点击稳定性 0-100 */
    private BigDecimal clickStability;

    /** 平均反应时间（毫秒） */
    private Integer avgReactionTimeMs;

    /** 疲劳评分 0-100 */
    private BigDecimal fatigueScore;

    /** 综合评分 0-100 */
    private BigDecimal overallScore;

    /** 建议文本 */
    private String recommendation;

    @TableLogic
    private Integer deleted;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
