package com.aga.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 辅助配置请求
 */
@Data
public class AssistConfigReq {

    @NotNull(message = "用户ID不能为空")
    private Long userId;

    @NotBlank(message = "配置名称不能为空")
    private String configName;

    private BigDecimal mouseSmoothing;
    private BigDecimal fineAimSlowdown;
    private BigDecimal tremorFilter;
    private BigDecimal overshootDamping;
    private Integer clickDebounceMs;
    private Boolean adsToggle;
    private Boolean sprintToggle;
    private Boolean crouchToggle;
}
