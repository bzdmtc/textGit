package com.example.smart_learning.search.dto;

import java.util.List;

public record SearchResultDto(
        long total,
        int took,
        int page,
        int size,
        boolean degraded,
        CorrectionDto corrected,
        List<SearchItemDto> items
) {
}
