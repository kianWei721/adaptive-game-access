package com.aga.dto;

import com.aga.entity.AssistConfig;
import com.aga.entity.TrainingSession;
import com.aga.entity.User;
import com.aga.entity.UserProfile;
import lombok.Data;

import java.util.List;

/**
 * 用户综合报告
 */
@Data
public class UserReportResp {

    private User user;
    private UserProfile profile;
    private List<TrainingSession> recentSessions;
    private AssistConfig currentConfig;
    private TrainingStatisticsResp statistics;
}
