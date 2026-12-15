package com.example.smart_learning.analytics.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 后台用户画像视图：用户基础信息 + 全量累计特征 + 画像标签。
 */
public record UserProfileDto(
        Long userId,
        String account,
        String realname,
        String nickname,
        Long eventCount,
        Long clickCount,
        Long likeCount,
        Long favoriteCount,
        Long shareCount,
        Long viewCount,
        Long dwellSeconds,
        Integer activeDays,
        List<String> preferredSubjects,
        List<String> interestTags,
        List<AffinityDto> targetAffinity,
        BigDecimal activeScore,
        LocalDateTime lastActiveAt,
        LocalDateTime computedAt
) {
}
