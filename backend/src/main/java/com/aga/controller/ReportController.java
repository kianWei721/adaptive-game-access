package com.aga.controller;

import com.aga.common.CommonResult;
import com.aga.dto.SessionReportResp;
import com.aga.dto.UserReportResp;
import com.aga.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 报告接口
 */
@Tag(name = "报告模块")
@RestController
@RequestMapping("/api/report")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @Operation(summary = "获取用户综合报告")
    @GetMapping("/user/{userId}")
    public CommonResult<UserReportResp> userReport(@PathVariable Long userId) {
        return CommonResult.success(reportService.getUserReport(userId));
    }

    @Operation(summary = "获取单次训练报告")
    @GetMapping("/session/{sessionId}")
    public CommonResult<SessionReportResp> sessionReport(@PathVariable Long sessionId) {
        return CommonResult.success(reportService.getSessionReport(sessionId));
    }
}
