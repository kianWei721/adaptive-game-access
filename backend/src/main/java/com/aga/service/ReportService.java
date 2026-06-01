package com.aga.service;

import com.aga.dto.SessionReportResp;
import com.aga.dto.UserReportResp;

public interface ReportService {

    /** 生成用户综合报告 */
    UserReportResp getUserReport(Long userId);

    /** 生成单次训练报告 */
    SessionReportResp getSessionReport(Long sessionId);
}
