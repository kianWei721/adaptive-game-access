package com.aga.service;

import com.aga.entity.UserProfile;
import com.baomidou.mybatisplus.extension.service.IService;

public interface UserProfileService extends IService<UserProfile> {

    /** 根据用户最近训练数据生成/更新画像 */
    UserProfile generateProfile(Long userId);

    /** 获取用户最新画像 */
    UserProfile getLatestByUserId(Long userId);
}
