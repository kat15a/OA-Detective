package com.oadetective.dto;

import com.oadetective.domain.MistakeCategory;
import java.util.List;
import java.util.Map;

public record AnalyzerResponseDto(
        MistakeCategory primary_category,
        MistakeCategory secondary_category,
        double confidence_score,
        String detected_complexity,
        String root_cause_summary,
        List<Map<String, Object>> line_annotations,
        List<Map<String, Object>> failing_test_cases,
        Map<String, Object> static_signals,
        String suggested_fix,
        String analysis_source
) {}
