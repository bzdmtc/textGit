package com.example.smart_learning.analytics.controller;

import com.example.smart_learning.analytics.dto.UserProfileDetailDto;
import com.example.smart_learning.analytics.dto.UserProfileDto;
import com.example.smart_learning.analytics.service.ProfileAggregationService;
import com.example.smart_learning.analytics.service.UserProfileQueryService;
import com.example.smart_learning.common.api.ApiResponse;
import com.example.smart_learning.common.api.PageResult;
import com.example.smart_learning.security.RequiresPriv;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/profiles")
public class UserProfileAdminController {

    private final UserProfileQueryService queryService;
    private final ProfileAggregationService aggregationService;

    public UserProfileAdminController(UserProfileQueryService queryService,
                                      ProfileAggregationService aggregationService) {
        this.queryService = queryService;
        this.aggregationService = aggregationService;
    }

    // 画像分页，支持账号/姓名/昵称检索
    @GetMapping
    @RequiresPriv(module = "analytics", method = "browse")
    public ApiResponse<PageResult<UserProfileDto>> page(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.success(queryService.page(keyword, page, size));
    }

    // 画像快照 + Redis 实时特征
    @GetMapping("/{userId}")
    @RequiresPriv(module = "analytics", method = "browse")
    public ApiResponse<UserProfileDetailDto> detail(@PathVariable Long userId) {
        return ApiResponse.success(queryService.detail(userId));
    }

    /** 联调/验收用：立即执行一次聚合，不必等待定时任务。 */
    @PostMapping("/aggregate")
    @RequiresPriv(module = "analytics", method = "browse")
    public ApiResponse<Void> aggregate() {
        aggregationService.aggregate();
        return ApiResponse.success();
    }
}
