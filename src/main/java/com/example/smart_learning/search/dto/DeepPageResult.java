package com.example.smart_learning.search.dto;

import com.example.smart_learning.search.document.DemoPageDocument;

import java.util.List;

public record DeepPageResult(
        String mode,
        String keyword,
        long afterId,
        int size,
        long tookMs,
        String note,
        List<DemoPageDocument> items
) {
}
