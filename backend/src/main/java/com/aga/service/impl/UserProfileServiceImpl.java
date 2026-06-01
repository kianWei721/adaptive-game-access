package com.aga.service.impl;

import com.aga.algorithm.ProfileAnalyzer;
import com.aga.entity.TrainingSession;
import com.aga.entity.UserProfile;
import com.aga.exception.BusinessException;
import com.aga.mapper.UserProfileMapper;
import com.aga.service.TrainingSessionService;
import com.aga.service.UserProfileService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class UserProfileServiceImpl extends ServiceImpl<UserProfileMapper, UserProfile>
        implements UserProfileService {

    private final TrainingSessionService trainingSessionService;
    private final ProfileAnalyzer profileAnalyzer;

    @Override
    public UserProfile generateProfile(Long userId) {
        // 获取用户所有训练会话（按时间排序）
        List<TrainingSession> sessions = trainingSessionService.list(
                new LambdaQueryWrapper<TrainingSession>()
                        .eq(TrainingSession::getUserId, userId)
                        .orderByAsc(TrainingSession::getCreateTime)
        );

        if (sessions.isEmpty()) {
            throw new BusinessException(400, "暂无训练数据，无法生成画像");
        }

        // 使用算法分析生成画像
        UserProfile profile = profileAnalyzer.analyze(sessions);
        profile.setUserId(userId);
        profile.setCreateTime(LocalDateTime.now());
        profile.setUpdateTime(LocalDateTime.now());
        profile.setDeleted(0);

        // 检查是否已有画像，有则更新，无则新增
        UserProfile existing = getLatestByUserId(userId);
        if (existing != null) {
            profile.setId(existing.getId());
            updateById(profile);
        } else {
            save(profile);
        }

        return profile;
    }

    @Override
    public UserProfile getLatestByUserId(Long userId) {
        return getOne(new LambdaQueryWrapper<UserProfile>()
                .eq(UserProfile::getUserId, userId)
                .orderByDesc(UserProfile::getUpdateTime)
                .last("LIMIT 1"));
    }
}
