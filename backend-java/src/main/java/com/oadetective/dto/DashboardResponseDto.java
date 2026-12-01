package com.oadetective.dto;

import java.util.List;
import java.util.Map;

public record DashboardResponseDto(
        String studentName,
        String targetRole,
        int totalSubmissions,
        double averageTestPassRate,
        String topWeaknessCategory,
        String topWeaknessDisplayName,
        List<CategoryStatDto> categoryBreakdown,
        List<TopicWeaknessDto> topicMatrix,
        Map<String, Integer> languageBreakdown,
        List<TrendPointDto> passRateTrend,
        List<SubmissionViewDto> recentSubmissions
) {
    public record CategoryStatDto(
            String category,
            String displayName,
            String description,
            int count,
            double percentage,
            double avgConfidence
    ) {}

    public record TopicWeaknessDto(
            String topic,
            int totalAttempts,
            double avgPassRate,
            String dominantWeakness,
            Map<String, Integer> categoryCounts
    ) {}

    public record TrendPointDto(
            Long submissionId,
            String title,
            String companyTag,
            double passRate,
            String primaryCategory,
            String submittedAt
    ) {}
}
