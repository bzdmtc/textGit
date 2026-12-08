package com.example.smart_learning.search.dto;

public record RebuildResult(String index, long dbCount, long esCount, long tookMs) {
}
