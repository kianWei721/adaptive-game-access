package com.aga.service;

import com.aga.common.PageResult;
import com.aga.dto.TrainingStatisticsResp;
import com.aga.entity.TrainingSession;
import com.baomidou.mybatisplus.extension.service.IService;

public interface TrainingSessionService extends IService<TrainingSession> {

    PageResult<TrainingSession> pageByUserId(Long userId, Integer pageNum, Integer pageSize);

    TrainingStatisticsResp getStatistics(Long userId);
}
