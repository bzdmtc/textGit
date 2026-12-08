package com.example.smart_learning.chat.dto;

public final class LlmDtos {

    private LlmDtos() {
    }

    public record SettingsView(String provider,
                               String baseUrl,
                               String model,
                               String keyMask,
                               boolean hasKey,
                               double temperature,
                               int maxTokens,
                               boolean enabled,
                               String source) {
    }

    public record SettingsRequest(String provider,
                                  String baseUrl,
                                  String model,
                                  String apiKey,
                                  Double temperature,
                                  Integer maxTokens,
                                  Boolean enabled) {
    }

    public record TestResult(boolean ok, String message, long latencyMs, String reply) {
    }
}
