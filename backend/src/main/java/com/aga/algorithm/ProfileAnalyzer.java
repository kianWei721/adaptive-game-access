package com.aga.algorithm;

import com.aga.entity.AssistConfig;
import com.aga.entity.TrainingSession;
import com.aga.entity.UserProfile;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * 能力画像分析器 - 基于规则的算法（一期不接 AI）
 *
 * 规则说明：
 * 1. tremor_score: 根据各训练会话的抖动评分加权平均
 * 2. overshoot_count: 所有会话过冲次数的平均值
 * 3. click_stability: 根据点击偏移量计算稳定性评分
 * 4. reaction_time_ms: 近期会话反应时间加权平均
 * 5. fatigue_score: 根据前后半段训练表现差异计算
 * 6. 综合评分和推荐配置基于以上指标生成
 */
@Component
public class ProfileAnalyzer {

    private static final BigDecimal MAX_OFFSET = new BigDecimal("50.0"); // 最大偏移像素阈值

    /**
     * 根据训练会话列表生成用户能力画像
     */
    public UserProfile analyze(List<TrainingSession> sessions) {
        UserProfile profile = new UserProfile();

        if (sessions == null || sessions.isEmpty()) {
            profile.setTremorScore(BigDecimal.ZERO);
            profile.setOvershootCount(0);
            profile.setClickStability(new BigDecimal("100.00"));
            profile.setAvgReactionTimeMs(0);
            profile.setFatigueScore(BigDecimal.ZERO);
            profile.setOverallScore(new BigDecimal("100.00"));
            profile.setRecommendation("暂无训练数据，请先完成训练。");
            return profile;
        }

        int size = sessions.size();

        // 1. 抖动评分：所有会话抖动评分的加权平均（近期权重更高）
        BigDecimal tremorSum = BigDecimal.ZERO;
        BigDecimal weightSum = BigDecimal.ZERO;
        for (int i = 0; i < size; i++) {
            BigDecimal weight = BigDecimal.valueOf(1 + i); // 越新的会话权重越大
            BigDecimal score = sessions.get(i).getTremorScore() != null
                    ? sessions.get(i).getTremorScore() : BigDecimal.ZERO;
            tremorSum = tremorSum.add(score.multiply(weight));
            weightSum = weightSum.add(weight);
        }
        BigDecimal tremorScore = tremorSum.divide(weightSum, 2, RoundingMode.HALF_UP);
        profile.setTremorScore(tremorScore);

        // 2. 过冲次数：平均每次会话的过冲次数
        int totalOvershoot = sessions.stream()
                .mapToInt(s -> s.getOvershootCount() != null ? s.getOvershootCount() : 0)
                .sum();
        profile.setOvershootCount(totalOvershoot / size);

        // 3. 点击稳定性：根据平均偏移量计算 (100 - (avgOffset/maxOffset)*100)
        BigDecimal avgOffset = sessions.stream()
                .map(s -> s.getAvgClickOffset() != null ? s.getAvgClickOffset() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(size), 2, RoundingMode.HALF_UP);
        BigDecimal stability = BigDecimal.valueOf(100).subtract(
                avgOffset.divide(MAX_OFFSET, 4, RoundingMode.HALF_UP)
                        .multiply(BigDecimal.valueOf(100))
        ).max(BigDecimal.ZERO).min(BigDecimal.valueOf(100));
        profile.setClickStability(stability.setScale(2, RoundingMode.HALF_UP));

        // 4. 反应时间：加权平均
        int reactionSum = 0;
        int reactionWeight = 0;
        for (int i = 0; i < size; i++) {
            int w = 1 + i;
            int rt = sessions.get(i).getAvgReactionTimeMs() != null
                    ? sessions.get(i).getAvgReactionTimeMs() : 0;
            reactionSum += rt * w;
            reactionWeight += w;
        }
        profile.setAvgReactionTimeMs(reactionWeight > 0 ? reactionSum / reactionWeight : 0);

        // 5. 疲劳评分：比较前半段和后半段的表现差异
        BigDecimal fatigueScore = calculateFatigue(sessions);
        profile.setFatigueScore(fatigueScore);

        // 6. 综合评分（加权组合）
        BigDecimal overall = calculateOverallScore(profile);
        profile.setOverallScore(overall);

        // 7. 生成建议文本
        profile.setRecommendation(generateRecommendation(profile));

        return profile;
    }

    /**
     * 根据用户画像生成推荐辅助配置
     */
    public AssistConfig recommend(UserProfile profile) {
        AssistConfig config = new AssistConfig();
        config.setSource("recommended");
        config.setEnabled(false);

        // 高抖动 -> 提高鼠标平滑和抖动过滤
        BigDecimal tremor = profile.getTremorScore() != null ? profile.getTremorScore() : BigDecimal.ZERO;
        config.setMouseSmoothing(tremor.multiply(new BigDecimal("0.01")).min(new BigDecimal("1.00")).setScale(2, RoundingMode.HALF_UP));
        config.setTremorFilter(tremor.multiply(new BigDecimal("0.01")).min(new BigDecimal("1.00")).setScale(2, RoundingMode.HALF_UP));

        // 高过冲 -> 提高过冲阻尼和精准瞄准减速
        int overshoot = profile.getOvershootCount() != null ? profile.getOvershootCount() : 0;
        BigDecimal overshootFactor = BigDecimal.valueOf(Math.min(overshoot * 0.1, 1.0));
        config.setOvershootDamping(overshootFactor.setScale(2, RoundingMode.HALF_UP));
        config.setFineAimSlowdown(overshootFactor.multiply(new BigDecimal("0.8")).setScale(2, RoundingMode.HALF_UP));

        // 低点击稳定性 -> 增加点击防抖
        BigDecimal stability = profile.getClickStability() != null ? profile.getClickStability() : BigDecimal.valueOf(100);
        int debounce = BigDecimal.valueOf(100).subtract(stability).intValue() * 2;
        config.setClickDebounceMs(Math.max(0, Math.min(debounce, 200)));

        // 高疲劳 -> 启用切换模式以减少持续按键
        BigDecimal fatigue = profile.getFatigueScore() != null ? profile.getFatigueScore() : BigDecimal.ZERO;
        boolean enableToggles = fatigue.compareTo(new BigDecimal("50")) > 0;
        config.setAdsToggle(enableToggles);
        config.setSprintToggle(enableToggles);
        config.setCrouchToggle(fatigue.compareTo(new BigDecimal("70")) > 0);

        // 配置名称
        config.setConfigName("推荐配置 - " + getProfileLevel(profile));

        return config;
    }

    /**
     * 计算疲劳评分：比较前半段和后半段训练的命中率和反应时间差异
     */
    private BigDecimal calculateFatigue(List<TrainingSession> sessions) {
        if (sessions.size() < 2) {
            return BigDecimal.ZERO;
        }

        int mid = sessions.size() / 2;
        List<TrainingSession> firstHalf = sessions.subList(0, mid);
        List<TrainingSession> secondHalf = sessions.subList(mid, sessions.size());

        // 前半段平均命中率
        double firstHitRate = firstHalf.stream()
                .mapToDouble(s -> s.getHitRate() != null ? s.getHitRate().doubleValue() : 0)
                .average().orElse(0);
        // 后半段平均命中率
        double secondHitRate = secondHalf.stream()
                .mapToDouble(s -> s.getHitRate() != null ? s.getHitRate().doubleValue() : 0)
                .average().orElse(0);

        // 前半段平均反应时间
        double firstReaction = firstHalf.stream()
                .mapToDouble(s -> s.getAvgReactionTimeMs() != null ? s.getAvgReactionTimeMs() : 0)
                .average().orElse(0);
        // 后半段平均反应时间
        double secondReaction = secondHalf.stream()
                .mapToDouble(s -> s.getAvgReactionTimeMs() != null ? s.getAvgReactionTimeMs() : 0)
                .average().orElse(0);

        // 命中率下降和反应时间上升都是疲劳的表现
        double hitRateDecline = Math.max(0, firstHitRate - secondHitRate) * 100;
        double reactionIncrease = secondReaction > 0 ? Math.max(0, (secondReaction - firstReaction) / secondReaction * 100) : 0;

        double fatigue = (hitRateDecline * 0.6 + reactionIncrease * 0.4);
        return BigDecimal.valueOf(Math.min(fatigue, 100)).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * 计算综合评分
     */
    private BigDecimal calculateOverallScore(UserProfile profile) {
        // 各指标权重：抖动20%, 过冲15%, 点击稳定性25%, 反应时间25%, 疲劳15%
        double tremorPart = (100 - profile.getTremorScore().doubleValue()) * 0.20;
        double overshootPart = Math.max(0, 100 - profile.getOvershootCount() * 10) * 0.15;
        double stabilityPart = profile.getClickStability().doubleValue() * 0.25;
        // 反应时间：300ms 以下为满分，1000ms 以上为0分
        double reactionNorm = Math.max(0, Math.min(100, (1000 - profile.getAvgReactionTimeMs()) / 7.0));
        double reactionPart = reactionNorm * 0.25;
        double fatiguePart = (100 - profile.getFatigueScore().doubleValue()) * 0.15;

        double overall = tremorPart + overshootPart + stabilityPart + reactionPart + fatiguePart;
        return BigDecimal.valueOf(Math.max(0, Math.min(100, overall))).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * 生成建议文本
     */
    private String generateRecommendation(UserProfile profile) {
        StringBuilder sb = new StringBuilder();

        if (profile.getTremorScore().compareTo(new BigDecimal("50")) > 0) {
            sb.append("检测到较高的手部抖动，建议启用鼠标平滑和抖动过滤功能。");
        }
        if (profile.getOvershootCount() > 5) {
            sb.append("过冲次数偏多，建议启用过冲阻尼和精准瞄准减速。");
        }
        if (profile.getClickStability().compareTo(new BigDecimal("60")) < 0) {
            sb.append("点击稳定性较低，建议增加点击防抖延迟。");
        }
        if (profile.getAvgReactionTimeMs() > 600) {
            sb.append("反应时间偏长，建议适当降低精准瞄准减速比例。");
        }
        if (profile.getFatigueScore().compareTo(new BigDecimal("50")) > 0) {
            sb.append("检测到明显疲劳迹象，建议启用按键切换模式并适当休息。");
        }

        if (sb.isEmpty()) {
            sb.append("各项指标表现良好，继续保持训练即可。");
        }

        return sb.toString();
    }

    private String getProfileLevel(UserProfile profile) {
        double score = profile.getOverallScore().doubleValue();
        if (score >= 80) return "轻度辅助";
        if (score >= 60) return "中度辅助";
        if (score >= 40) return "较强辅助";
        return "强力辅助";
    }
}
