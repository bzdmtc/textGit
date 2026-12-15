package com.example.smart_learning.analytics.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 实时推荐结果。
 *
 * <p>strategy 说明：
 * <ul>
 *   <li>REALTIME：来自 Redis 实时特征（近 N 天行为）</li>
 *   <li>PROFILE：Redis 无数据时回退到定时聚合画像快照</li>
 *   <li>POPULAR：无行为数据时按热门课程兜底</li>
 * </ul>
 */
public record RecommendationDto(
        List<RecommendedCourseDto> items,
        String strategy,
        List<String> preferredSubjects,
        List<Long> recentlyViewedCourseIds,
        LocalDateTime generatedAt
) {
}
