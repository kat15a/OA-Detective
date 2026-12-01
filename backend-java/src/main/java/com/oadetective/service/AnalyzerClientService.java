package com.oadetective.service;

import com.oadetective.domain.AssessmentSubmission;
import com.oadetective.domain.MistakeCategory;
import com.oadetective.dto.AnalyzerResponseDto;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class AnalyzerClientService {
    private static final Logger log = LoggerFactory.getLogger(AnalyzerClientService.class);
    private static final Pattern TODO_PATTERN = Pattern.compile("(TODO|FIXME|pass\\b|UnsupportedOperationException|NotImplementedError)");

    private final RestClient restClient;

    public AnalyzerClientService(
            @Value("${oa-detective.analyzer.base-url:http://localhost:5001}") String baseUrl,
            @Value("${oa-detective.analyzer.timeout-ms:15000}") int timeoutMs) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Math.min(timeoutMs, 5000));
        factory.setReadTimeout(timeoutMs);
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .build();
    }

    public AnalyzerResponseDto analyze(AssessmentSubmission submission) {
        try {
            Map<String, Object> payload = Map.ofEntries(
                    Map.entry("title", submission.getTitle()),
                    Map.entry("topic", submission.getTopic()),
                    Map.entry("language", submission.getLanguage()),
                    Map.entry("problem_statement", submission.getProblemStatement()),
                    Map.entry("constraints_text", submission.getConstraintsText()),
                    Map.entry("expected_complexity", submission.getExpectedComplexity()),
                    Map.entry("submitted_code", submission.getSubmittedCode()),
                    Map.entry("verdict", submission.getVerdict()),
                    Map.entry("passed_tests", submission.getPassedTests()),
                    Map.entry("total_tests", submission.getTotalTests())
            );

            AnalyzerResponseDto response = restClient.post()
                    .uri("/analyze")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(AnalyzerResponseDto.class);

            if (response != null && response.primary_category() != null) {
                return response;
            }
        } catch (Exception ex) {
            log.warn("Python analyzer unavailable, using Java fallback heuristics: {}", ex.getMessage());
        }
        return fallbackAnalyze(submission);
    }

    public AnalyzerResponseDto fallbackAnalyze(AssessmentSubmission sub) {
        String code = sub.getSubmittedCode() == null ? "" : sub.getSubmittedCode();
        String verdict = sub.getVerdict() == null ? "WRONG_ANSWER" : sub.getVerdict().toUpperCase();
        double passRatio = sub.getTotalTests() > 0 ? (double) sub.getPassedTests() / sub.getTotalTests() : 0.0;

        MistakeCategory primary;
        MistakeCategory secondary = null;
        String detectedComplexity = "O(n)";
        String reason;
        String fix;

        Matcher todoMatcher = TODO_PATTERN.matcher(code);
        boolean hasNestedLoop = countLoopKeywords(code) >= 2 && !code.contains("left += 1");

        if (todoMatcher.find()) {
            primary = MistakeCategory.INCOMPLETE_SOLUTION;
            reason = "Submission contains unfinished TODO/stub markers (" + todoMatcher.group(1) + ") leaving core logic incomplete.";
            fix = "Complete the unimplemented algorithm sections and verify every branch returns a valid answer.";
        } else if ("TIME_LIMIT_EXCEEDED".equals(verdict) || (hasNestedLoop && sub.getConstraintsText().contains("10^"))) {
            primary = MistakeCategory.TIME_COMPLEXITY;
            detectedComplexity = "O(n^2)";
            reason = "Nested loop structure scales quadratically and exceeds OA time limits for large input constraints.";
            fix = "Replace nested scanning with " + sub.getExpectedComplexity() + " state (hash map, sliding window, or prefix state).";
        } else if ("RUNTIME_ERROR".equals(verdict) || code.contains("== \"") || code.contains("<= ") && code.contains(".length")) {
            primary = MistakeCategory.IMPLEMENTATION_BUG;
            reason = "Implementation bug detected in indexing bounds, reference equality, or runtime safety.";
            fix = "Audit loop bounds (< length), String .equals() comparisons, and pointer updates.";
        } else if (passRatio >= 0.75 || code.contains("best = 1") || code.contains("(left + right) / 2")) {
            primary = MistakeCategory.EDGE_CASE;
            reason = "Passes most cases (" + sub.getPassedTests() + "/" + sub.getTotalTests() + ") but fails boundary/empty/overflow inputs.";
            fix = "Add explicit empty/single-element guards and neutralize accumulator initialization.";
        } else {
            primary = MistakeCategory.LOGIC_ERROR;
            reason = "Core algorithmic invariant or transition fails on non-trivial cases in " + sub.getTopic() + ".";
            fix = "Re-check state transition equations, sorting/merging conditions, and comparator boundaries.";
        }

        if (primary == MistakeCategory.LOGIC_ERROR && hasNestedLoop) {
            secondary = MistakeCategory.TIME_COMPLEXITY;
        }

        return new AnalyzerResponseDto(
                primary,
                secondary,
                0.81,
                detectedComplexity,
                reason,
                List.of(Map.of("line", 1, "severity", "HIGH", "category", primary.name(), "message", reason)),
                List.of(Map.of(
                        "input", "Adversarial " + sub.getTopic() + " boundary case",
                        "expected", "Matches " + sub.getExpectedComplexity() + " specification",
                        "actual_behavior", verdict,
                        "reason", reason
                )),
                Map.of("detected_complexity", detectedComplexity, "fallback", true),
                fix,
                "JAVA_FALLBACK_ENGINE"
        );
    }

    private int countLoopKeywords(String code) {
        int count = 0;
        for (String line : code.split("\\R")) {
            String trimmed = line.trim();
            if (trimmed.startsWith("for ") || trimmed.startsWith("for(") || trimmed.startsWith("while ") || trimmed.startsWith("while(")) {
                count++;
            }
        }
        return count;
    }
}
