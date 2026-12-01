package com.oadetective.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "mistake_analyses")
public class MistakeAnalysis {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "submission_id", nullable = false, unique = true)
    private AssessmentSubmission submission;

    @Enumerated(EnumType.STRING)
    @Column(name = "primary_category", nullable = false, length = 32)
    private MistakeCategory primaryCategory;

    @Enumerated(EnumType.STRING)
    @Column(name = "secondary_category", length = 32)
    private MistakeCategory secondaryCategory;

    @Column(name = "confidence_score", nullable = false)
    private double confidenceScore;

    @Column(name = "detected_complexity", nullable = false, length = 64)
    private String detectedComplexity;

    @Lob
    @Column(name = "root_cause_summary", nullable = false, columnDefinition = "TEXT")
    private String rootCauseSummary;

    @Lob
    @Column(name = "line_annotations_json", nullable = false, columnDefinition = "TEXT")
    private String lineAnnotationsJson;

    @Lob
    @Column(name = "failing_test_cases_json", nullable = false, columnDefinition = "TEXT")
    private String failingTestCasesJson;

    @Lob
    @Column(name = "static_signals_json", nullable = false, columnDefinition = "TEXT")
    private String staticSignalsJson;

    @Lob
    @Column(name = "suggested_fix", nullable = false, columnDefinition = "TEXT")
    private String suggestedFix;

    @Column(name = "analysis_source", nullable = false, length = 64)
    private String analysisSource = "AST_STATIC_ENGINE";

    @Column(name = "analyzed_at", nullable = false)
    private Instant analyzedAt = Instant.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public AssessmentSubmission getSubmission() { return submission; }
    public void setSubmission(AssessmentSubmission submission) { this.submission = submission; }
    public MistakeCategory getPrimaryCategory() { return primaryCategory; }
    public void setPrimaryCategory(MistakeCategory primaryCategory) { this.primaryCategory = primaryCategory; }
    public MistakeCategory getSecondaryCategory() { return secondaryCategory; }
    public void setSecondaryCategory(MistakeCategory secondaryCategory) { this.secondaryCategory = secondaryCategory; }
    public double getConfidenceScore() { return confidenceScore; }
    public void setConfidenceScore(double confidenceScore) { this.confidenceScore = confidenceScore; }
    public String getDetectedComplexity() { return detectedComplexity; }
    public void setDetectedComplexity(String detectedComplexity) { this.detectedComplexity = detectedComplexity; }
    public String getRootCauseSummary() { return rootCauseSummary; }
    public void setRootCauseSummary(String rootCauseSummary) { this.rootCauseSummary = rootCauseSummary; }
    public String getLineAnnotationsJson() { return lineAnnotationsJson; }
    public void setLineAnnotationsJson(String lineAnnotationsJson) { this.lineAnnotationsJson = lineAnnotationsJson; }
    public String getFailingTestCasesJson() { return failingTestCasesJson; }
    public void setFailingTestCasesJson(String failingTestCasesJson) { this.failingTestCasesJson = failingTestCasesJson; }
    public String getStaticSignalsJson() { return staticSignalsJson; }
    public void setStaticSignalsJson(String staticSignalsJson) { this.staticSignalsJson = staticSignalsJson; }
    public String getSuggestedFix() { return suggestedFix; }
    public void setSuggestedFix(String suggestedFix) { this.suggestedFix = suggestedFix; }
    public String getAnalysisSource() { return analysisSource; }
    public void setAnalysisSource(String analysisSource) { this.analysisSource = analysisSource; }
    public Instant getAnalyzedAt() { return analyzedAt; }
    public void setAnalyzedAt(Instant analyzedAt) { this.analyzedAt = analyzedAt; }
}
