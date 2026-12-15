package com.example.smart_learning.permission.dto;

public record AuditRestoreResult(
        String targetType,
        String targetId,
        String action,
        String message
) {
}
