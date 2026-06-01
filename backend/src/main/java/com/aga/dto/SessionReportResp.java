package com.aga.dto;

import com.aga.entity.TrainingSession;
import com.aga.entity.UserProfile;
import lombok.Data;

/**
 * 单次训练报告
 */
@Data
public class SessionReportResp {

    private TrainingSession session;
    private UserProfile profile;
}
