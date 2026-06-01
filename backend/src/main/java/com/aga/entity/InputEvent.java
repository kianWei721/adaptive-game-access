package com.aga.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 输入事件实体（一期可选）
 */
@Data
@TableName("aga_input_event")
public class InputEvent {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long sessionId;

    /** 事件类型 */
    private String eventType;

    private BigDecimal x;
    private BigDecimal y;
    private BigDecimal targetX;
    private BigDecimal targetY;

    /** 事件时间戳（毫秒） */
    private Long timestampMs;

    /** 扩展数据 JSON */
    private String extra;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
