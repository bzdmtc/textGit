package com.example.smart_learning.search.dto;

import java.math.BigDecimal;
import java.util.Map;

public record SearchItemDto(
        String type,
        Long id,
        String title,
        String titleHtml,
        String summary,
        String summaryHtml,
        BigDecimal price,
        String coverUrl,
        Map<String, Object> extra,
        double score
) {
}
