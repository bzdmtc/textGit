package com.example.smart_learning.permission.dto;

//恢复结果 DTO
public record AuditRestoreResult(
        String targetType,
        String targetId,
        String action,
        String message
) {
}
