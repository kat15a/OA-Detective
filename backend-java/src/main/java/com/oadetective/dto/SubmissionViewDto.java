package com.oadetective.dto;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record SubmissionViewDto(
        Long id,
        Long studentId,
        String title,
        String companyTag,
        String platform,
        String topic,
        String difficulty,
        String language,
        String problemStatement,
        String constraintsText,
        String expectedComplexity,
        String submittedCode,
        String verdict,
        int passedTests,
        int totalTests,
        Integer runtimeMs,
        Instant submittedAt,
        AnalysisViewDto analysis
) {
    public record AnalysisViewDto(
            String primaryCategory,
            String primaryDisplayName,
            String secondaryCategory,
            double confidenceScore,
            String detectedComplexity,
            String rootCauseSummary,
            List<Map<String, Object>> lineAnnotations,
            List<Map<String, Object>> failingTestCases,
            Map<String, Object> staticSignals,
            String suggestedFix,
            String analysisSource,
            Instant analyzedAt
    ) {}
}
