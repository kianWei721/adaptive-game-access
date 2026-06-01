package com.aga.service;

import com.aga.entity.AssistConfig;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

public interface AssistConfigService extends IService<AssistConfig> {

    /** 根据用户画像生成推荐配置 */
    AssistConfig recommend(Long userId);

    /** 获取用户的所有配置 */
    List<AssistConfig> listByUserId(Long userId);

    /** 获取用户当前启用的配置 */
    AssistConfig getCurrentEnabled(Long userId);

    /** 启用指定配置（同时禁用其他配置） */
    void enableConfig(Long id);
}
