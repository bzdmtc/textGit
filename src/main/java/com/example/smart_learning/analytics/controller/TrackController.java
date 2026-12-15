package com.example.smart_learning.analytics.controller;

import com.example.smart_learning.analytics.dto.TrackBatchRequest;
import com.example.smart_learning.analytics.dto.TrackResponse;
import com.example.smart_learning.analytics.service.BehaviorTrackingService;
import com.example.smart_learning.common.api.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 埋点上报入口。匿名页面也可上报；若携带有效 JWT，则自动归集到当前用户。
 */
@RestController
@RequestMapping("/api/v1/track")
public class TrackController {

    private final BehaviorTrackingService trackingService;

    public TrackController(BehaviorTrackingService trackingService) {
        this.trackingService = trackingService;
    }

    // 批量接收埋点，单批最多 100 条
    @PostMapping("/events")
    public ApiResponse<TrackResponse> events(@Valid @RequestBody TrackBatchRequest request) {
        return ApiResponse.success(trackingService.track(request));
    }
}
