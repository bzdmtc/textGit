package com.example.smart_learning.analytics.controller;

import com.example.smart_learning.analytics.dto.RealtimeFeatureDto;
import com.example.smart_learning.analytics.dto.RecommendationDto;
import com.example.smart_learning.analytics.service.RecommendationService;
import com.example.smart_learning.analytics.service.UserProfileQueryService;
import com.example.smart_learning.common.api.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 当前登录用户的实时特征与实时推荐，可用于前台「学习偏好」「为你推荐」等场景。
 */
@RestController
@RequestMapping("/api/v1/profile")
public class ProfileFeatureController {

    private final UserProfileQueryService queryService;
    private final RecommendationService recommendationService;

    public ProfileFeatureController(UserProfileQueryService queryService,
                                    RecommendationService recommendationService) {
        this.queryService = queryService;
        this.recommendationService = recommendationService;
    }

    // 当前登录用户的实时特征
    @GetMapping("/me/features")
    public ApiResponse<RealtimeFeatureDto> myFeatures() {
        return ApiResponse.success(queryService.myFeatures());
    }

    // 基于实时特征为用户推荐课程
    @GetMapping("/me/recommendations")
    public ApiResponse<RecommendationDto> myRecommendations(@RequestParam(defaultValue = "4") int limit) {
        return ApiResponse.success(recommendationService.recommend(limit));
    }
}
