package com.example.smart_learning.analytics.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 实时特征：直接读 Redis 的近期行为窗口，不等待定时任务。
 */
public record RealtimeFeatureDto(
        Long userId,
        int windowDays,
        Map<String, Long> counts,
        long dwellSeconds,
        int activeDays,
        double activeScore,
        List<String> topSubjects,
        List<AffinityDto> topTargets,
        LocalDateTime lastActiveAt
) {
}
