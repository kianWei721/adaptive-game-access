package com.aga.controller;

import com.aga.common.CommonResult;
import com.aga.dto.AssistConfigReq;
import com.aga.entity.AssistConfig;
import com.aga.exception.BusinessException;
import com.aga.service.AssistConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 辅助配置接口
 */
@Tag(name = "辅助配置模块")
@RestController
@RequestMapping("/api/assist-config")
@RequiredArgsConstructor
public class AssistConfigController {

    private final AssistConfigService assistConfigService;

    @Operation(summary = "根据用户画像生成推荐配置")
    @PostMapping("/recommend/{userId}")
    public CommonResult<AssistConfig> recommend(@PathVariable Long userId) {
        return CommonResult.success(assistConfigService.recommend(userId));
    }

    @Operation(summary = "手动创建配置")
    @PostMapping
    public CommonResult<Long> create(@Valid @RequestBody AssistConfigReq req) {
        AssistConfig config = new AssistConfig();
        config.setUserId(req.getUserId());
        config.setConfigName(req.getConfigName());
        config.setMouseSmoothing(req.getMouseSmoothing());
        config.setFineAimSlowdown(req.getFineAimSlowdown());
        config.setTremorFilter(req.getTremorFilter());
        config.setOvershootDamping(req.getOvershootDamping());
        config.setClickDebounceMs(req.getClickDebounceMs());
        config.setAdsToggle(req.getAdsToggle());
        config.setSprintToggle(req.getSprintToggle());
        config.setCrouchToggle(req.getCrouchToggle());
        config.setSource("manual");
        config.setEnabled(false);
        config.setDeleted(0);
        config.setCreateTime(LocalDateTime.now());
        config.setUpdateTime(LocalDateTime.now());
        assistConfigService.save(config);
        return CommonResult.success(config.getId());
    }

    @Operation(summary = "更新配置")
    @PutMapping("/{id}")
    public CommonResult<Void> update(@PathVariable Long id, @Valid @RequestBody AssistConfigReq req) {
        AssistConfig config = assistConfigService.getById(id);
        if (config == null) {
            throw new BusinessException(404, "配置不存在");
        }
        config.setConfigName(req.getConfigName());
        config.setMouseSmoothing(req.getMouseSmoothing());
        config.setFineAimSlowdown(req.getFineAimSlowdown());
        config.setTremorFilter(req.getTremorFilter());
        config.setOvershootDamping(req.getOvershootDamping());
        config.setClickDebounceMs(req.getClickDebounceMs());
        config.setAdsToggle(req.getAdsToggle());
        config.setSprintToggle(req.getSprintToggle());
        config.setCrouchToggle(req.getCrouchToggle());
        config.setUpdateTime(LocalDateTime.now());
        assistConfigService.updateById(config);
        return CommonResult.success();
    }

    @Operation(summary = "获取用户所有配置")
    @GetMapping("/list")
    public CommonResult<List<AssistConfig>> list(@RequestParam Long userId) {
        return CommonResult.success(assistConfigService.listByUserId(userId));
    }

    @Operation(summary = "获取用户当前启用的配置")
    @GetMapping("/current")
    public CommonResult<AssistConfig> current(@RequestParam Long userId) {
        return CommonResult.success(assistConfigService.getCurrentEnabled(userId));
    }

    @Operation(summary = "启用配置")
    @PutMapping("/{id}/enable")
    public CommonResult<Void> enable(@PathVariable Long id) {
        assistConfigService.enableConfig(id);
        return CommonResult.success();
    }

    @Operation(summary = "删除配置")
    @DeleteMapping("/{id}")
    public CommonResult<Void> delete(@PathVariable Long id) {
        assistConfigService.removeById(id);
        return CommonResult.success();
    }
}
