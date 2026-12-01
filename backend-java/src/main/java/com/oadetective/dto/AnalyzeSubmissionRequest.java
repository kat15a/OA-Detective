package com.oadetective.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record AnalyzeSubmissionRequest(
        Long studentId,
        @NotBlank String title,
        String companyTag,
        String platform,
        @NotBlank String topic,
        String difficulty,
        @NotBlank String language,
        @NotBlank String problemStatement,
        String constraintsText,
        String expectedComplexity,
        @NotBlank String submittedCode,
        @NotBlank String verdict,
        @Min(0) int passedTests,
        @Min(1) int totalTests,
        Integer runtimeMs
) {}
