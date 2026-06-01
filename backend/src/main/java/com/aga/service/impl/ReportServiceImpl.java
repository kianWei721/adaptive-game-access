package com.aga.service.impl;

import com.aga.dto.SessionReportResp;
import com.aga.dto.TrainingStatisticsResp;
import com.aga.dto.UserReportResp;
import com.aga.entity.AssistConfig;
import com.aga.entity.TrainingSession;
import com.aga.entity.User;
import com.aga.entity.UserProfile;
import com.aga.exception.BusinessException;
import com.aga.service.*;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ReportServiceImpl implements ReportService {

    private final UserService userService;
    private final TrainingSessionService trainingSessionService;
    private final UserProfileService userProfileService;
    private final AssistConfigService assistConfigService;

    @Override
    public UserReportResp getUserReport(Long userId) {
        User user = userService.getById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        user.setPassword(null);

        UserReportResp resp = new UserReportResp();
        resp.setUser(user);
        resp.setProfile(userProfileService.getLatestByUserId(userId));
        resp.setCurrentConfig(assistConfigService.getCurrentEnabled(userId));
        resp.setStatistics(trainingSessionService.getStatistics(userId));

        // 最近10次训练
        List<TrainingSession> recent = trainingSessionService.list(
                new LambdaQueryWrapper<TrainingSession>()
                        .eq(TrainingSession::getUserId, userId)
                        .orderByDesc(TrainingSession::getCreateTime)
                        .last("LIMIT 10")
        );
        resp.setRecentSessions(recent);

        return resp;
    }

    @Override
    public SessionReportResp getSessionReport(Long sessionId) {
        TrainingSession session = trainingSessionService.getById(sessionId);
        if (session == null) {
            throw new BusinessException(404, "训练会话不存在");
        }

        SessionReportResp resp = new SessionReportResp();
        resp.setSession(session);
        resp.setProfile(userProfileService.getLatestByUserId(session.getUserId()));
        return resp;
    }
}
