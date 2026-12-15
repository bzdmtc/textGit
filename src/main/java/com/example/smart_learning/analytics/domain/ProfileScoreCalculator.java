package com.example.smart_learning.analytics.domain;

import java.util.Map;

/**
 * 活跃分 = 近 N 天各行为加权和 + 停留时长折算。
 * 纯函数，便于单测覆盖；停留贡献封顶 30 分，避免挂机刷分。
 */
public final class ProfileScoreCalculator {

    // 停留每分钟 0.2 分，封顶 30 分，避免挂机刷分
    private static final double DWELL_POINTS_PER_MINUTE = 0.2;
    private static final double DWELL_POINTS_CAP = 30.0;

    private ProfileScoreCalculator() {
    }

    public static double score(Map<String, Long> counts, long dwellSeconds) {
        if (counts == null || counts.isEmpty()) {
            return round(dwellPoints(dwellSeconds));
        }
        double total = 0.0;
        // 权重由 BehaviorEventType 定义：收藏 > 分享 > 点赞 > 点击 > 浏览
        for (BehaviorEventType type : BehaviorEventType.values()) {
            total += counts.getOrDefault(type.name(), 0L) * type.weight();
        }
        // 停留时长单独折算
        total += dwellPoints(dwellSeconds);
        return round(total);
    }

    private static double dwellPoints(long dwellSeconds) {
        if (dwellSeconds <= 0) {
            return 0.0;
        }
        return Math.min(dwellSeconds / 60.0 * DWELL_POINTS_PER_MINUTE, DWELL_POINTS_CAP);
    }

    private static double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
