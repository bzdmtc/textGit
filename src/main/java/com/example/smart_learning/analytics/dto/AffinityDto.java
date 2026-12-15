package com.example.smart_learning.analytics.dto;

/** 内容偏好：目标类型 + 目标 ID + 累计权重。 */
public record AffinityDto(String targetType, Long targetId, double score) {
}
