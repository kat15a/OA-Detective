package com.oadetective.dto;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record PracticePlanDto(
        Long id,
        Long studentId,
        String title,
        String focusSummary,
        int totalAssessmentsAnalyzed,
        Instant generatedAt,
        int completedCount,
        int totalCount,
        List<PracticeItemDto> items
) {
    public record PracticeItemDto(
            Long id,
            String weaknessCategory,
            String weaknessDisplayName,
            String topic,
            int priorityRank,
            int recurrenceCount,
            double priorityScore,
            String drillTitle,
            String rationale,
            List<String> checklist,
            List<Map<String, Object>> recommendedProblems,
            String status,
            Instant completedAt
    ) {}
}
