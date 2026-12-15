package com.example.smart_learning.analytics.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Map;

/**
 * 单条埋点事件。eventId 由前端生成，网络重试时用于幂等去重。
 */
public record TrackEventRequest(
        @Size(max = 64, message = "事件 ID 过长") String eventId,
        @NotBlank(message = "事件类型不能为空") String type,
        @Size(max = 32, message = "目标类型过长") String targetType,
        Long targetId,
        @Size(max = 300, message = "页面路径过长") String page,
        @Size(max = 32, message = "科目过长") String subject,
        @Min(value = 0, message = "停留时长不能为负数") Integer durationMs,
        Map<String, Object> metadata
) {
}
