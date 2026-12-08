package com.example.smart_learning.chat.controller;

import com.example.smart_learning.chat.dto.LlmDtos;
import com.example.smart_learning.chat.service.LlmSettingsService;
import com.example.smart_learning.common.api.ApiResponse;
import com.example.smart_learning.security.RequiresPriv;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/chat/ai-settings")
@RequiresPriv(module = "chat", method = "manage")
public class AiSettingsController {

    private final LlmSettingsService settingsService;

    public AiSettingsController(LlmSettingsService settingsService) {
        this.settingsService = settingsService;
    }

    @GetMapping
    public ApiResponse<LlmDtos.SettingsView> view() {
        return ApiResponse.success(settingsService.view());
    }

    @PutMapping
    public ApiResponse<LlmDtos.SettingsView> save(@RequestBody LlmDtos.SettingsRequest request) {
        return ApiResponse.success(settingsService.save(request));
    }

    @PostMapping("/test")
    public ApiResponse<LlmDtos.TestResult> test(@RequestBody(required = false) LlmDtos.SettingsRequest request) {
        return ApiResponse.success(settingsService.test(request));
    }
}
