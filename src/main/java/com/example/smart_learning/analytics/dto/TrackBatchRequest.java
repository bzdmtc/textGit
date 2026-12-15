package com.example.smart_learning.analytics.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record TrackBatchRequest(
        @NotEmpty(message = "事件列表不能为空")
        @Size(max = 100, message = "单次最多上报 100 条事件")
        List<@Valid TrackEventRequest> events,
        @Size(max = 64, message = "匿名 ID 过长") String anonymousId
) {
}
