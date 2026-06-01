package com.aga.service.impl;

import com.aga.algorithm.ProfileAnalyzer;
import com.aga.entity.AssistConfig;
import com.aga.entity.UserProfile;
import com.aga.exception.BusinessException;
import com.aga.mapper.AssistConfigMapper;
import com.aga.service.AssistConfigService;
import com.aga.service.UserProfileService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AssistConfigServiceImpl extends ServiceImpl<AssistConfigMapper, AssistConfig>
        implements AssistConfigService {

    private final UserProfileService userProfileService;
    private final ProfileAnalyzer profileAnalyzer;

    @Override
    public AssistConfig recommend(Long userId) {
        // 获取用户画像
        UserProfile profile = userProfileService.getLatestByUserId(userId);
        if (profile == null) {
            throw new BusinessException(400, "请先生成用户画像");
        }

        // 根据画像生成推荐配置
        AssistConfig config = profileAnalyzer.recommend(profile);
        config.setUserId(userId);
        config.setCreateTime(LocalDateTime.now());
        config.setUpdateTime(LocalDateTime.now());
        config.setDeleted(0);
        save(config);

        return config;
    }

    @Override
    public List<AssistConfig> listByUserId(Long userId) {
        return list(new LambdaQueryWrapper<AssistConfig>()
                .eq(AssistConfig::getUserId, userId)
                .orderByDesc(AssistConfig::getCreateTime));
    }

    @Override
    public AssistConfig getCurrentEnabled(Long userId) {
        return getOne(new LambdaQueryWrapper<AssistConfig>()
                .eq(AssistConfig::getUserId, userId)
                .eq(AssistConfig::getEnabled, true)
                .last("LIMIT 1"));
    }

    @Override
    @Transactional
    public void enableConfig(Long id) {
        AssistConfig config = getById(id);
        if (config == null) {
            throw new BusinessException(404, "配置不存在");
        }

        // 先禁用该用户的所有配置
        update(new LambdaUpdateWrapper<AssistConfig>()
                .eq(AssistConfig::getUserId, config.getUserId())
                .set(AssistConfig::getEnabled, false));

        // 再启用指定配置
        config.setEnabled(true);
        config.setUpdateTime(LocalDateTime.now());
        updateById(config);
    }
}
