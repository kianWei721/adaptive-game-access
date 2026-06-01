package com.aga.controller;

import com.aga.common.CommonResult;
import com.aga.common.PageResult;
import com.aga.dto.TrainingSessionReq;
import com.aga.dto.TrainingStatisticsResp;
import com.aga.entity.TrainingSession;
import com.aga.service.TrainingSessionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

/**
 * 训练会话接口
 */
@Tag(name = "训练模块")
@RestController
@RequestMapping("/api/training")
@RequiredArgsConstructor
public class TrainingController {

    private final TrainingSessionService trainingSessionService;

    @Operation(summary = "保存训练会话")
    @PostMapping("/session")
    public CommonResult<Long> createSession(@Valid @RequestBody TrainingSessionReq req) {
        TrainingSession session = new TrainingSession();
        session.setUserId(req.getUserId());
        session.setSessionType(req.getSessionType());
        session.setDurationMs(req.getDurationMs());
        session.setHitRate(req.getHitRate());
        session.setAvgClickOffset(req.getAvgClickOffset());
        session.setAvgReactionTimeMs(req.getAvgReactionTimeMs());
        session.setOvershootCount(req.getOvershootCount());
        session.setTremorScore(req.getTremorScore());
        session.setFatigueScore(req.getFatigueScore());
        session.setTotalShots(req.getTotalShots());
        session.setTotalHits(req.getTotalHits());
        session.setRawData(req.getRawData());
        session.setDeleted(0);
        session.setCreateTime(LocalDateTime.now());
        trainingSessionService.save(session);
        return CommonResult.success(session.getId());
    }

    @Operation(summary = "分页查询训练会话")
    @GetMapping("/session/page")
    public CommonResult<PageResult<TrainingSession>> pageSession(
            @RequestParam Long userId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        return CommonResult.success(trainingSessionService.pageByUserId(userId, pageNum, pageSize));
    }

    @Operation(summary = "获取训练会话详情")
    @GetMapping("/session/{id}")
    public CommonResult<TrainingSession> getSession(@PathVariable Long id) {
        return CommonResult.success(trainingSessionService.getById(id));
    }

    @Operation(summary = "获取训练统计")
    @GetMapping("/statistics")
    public CommonResult<TrainingStatisticsResp> getStatistics(@RequestParam Long userId) {
        return CommonResult.success(trainingSessionService.getStatistics(userId));
    }
}
