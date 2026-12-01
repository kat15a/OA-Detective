package com.oadetective.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.oadetective.domain.AssessmentSubmission;
import com.oadetective.domain.MistakeAnalysis;
import com.oadetective.dto.SubmissionViewDto;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class SubmissionMapper {
    private static final TypeReference<List<Map<String, Object>>> LIST_MAP_TYPE = new TypeReference<>() {};
    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {};
    private static final TypeReference<List<String>> LIST_STRING_TYPE = new TypeReference<>() {};

    private final ObjectMapper objectMapper;

    public SubmissionMapper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public SubmissionViewDto toDto(AssessmentSubmission sub) {
        MistakeAnalysis a = sub.getAnalysis();
        SubmissionViewDto.AnalysisViewDto analysisDto = null;
        if (a != null) {
            analysisDto = new SubmissionViewDto.AnalysisViewDto(
                    a.getPrimaryCategory().name(),
                    a.getPrimaryCategory().getDisplayName(),
                    a.getSecondaryCategory() != null ? a.getSecondaryCategory().name() : null,
                    a.getConfidenceScore(),
                    a.getDetectedComplexity(),
                    a.getRootCauseSummary(),
                    readListMap(a.getLineAnnotationsJson()),
                    readListMap(a.getFailingTestCasesJson()),
                    readMap(a.getStaticSignalsJson()),
                    a.getSuggestedFix(),
                    a.getAnalysisSource(),
                    a.getAnalyzedAt()
            );
        }

        return new SubmissionViewDto(
                sub.getId(),
                sub.getStudentId(),
                sub.getTitle(),
                sub.getCompanyTag(),
                sub.getPlatform(),
                sub.getTopic(),
                sub.getDifficulty(),
                sub.getLanguage(),
                sub.getProblemStatement(),
                sub.getConstraintsText(),
                sub.getExpectedComplexity(),
                sub.getSubmittedCode(),
                sub.getVerdict(),
                sub.getPassedTests(),
                sub.getTotalTests(),
                sub.getRuntimeMs(),
                sub.getSubmittedAt(),
                analysisDto
        );
    }

    public String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception ex) {
            return "[]";
        }
    }

    public List<Map<String, Object>> readListMap(String json) {
        if (json == null || json.isBlank()) return Collections.emptyList();
        try {
            return objectMapper.readValue(json, LIST_MAP_TYPE);
        } catch (Exception ex) {
            return Collections.emptyList();
        }
    }

    public Map<String, Object> readMap(String json) {
        if (json == null || json.isBlank()) return Collections.emptyMap();
        try {
            return objectMapper.readValue(json, MAP_TYPE);
        } catch (Exception ex) {
            return Collections.emptyMap();
        }
    }

    public List<String> readListString(String json) {
        if (json == null || json.isBlank()) return Collections.emptyList();
        try {
            return objectMapper.readValue(json, LIST_STRING_TYPE);
        } catch (Exception ex) {
            return Collections.emptyList();
        }
    }
}
