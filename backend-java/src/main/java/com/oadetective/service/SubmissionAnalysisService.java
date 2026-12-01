package com.oadetective.service;

import com.oadetective.domain.AssessmentSubmission;
import com.oadetective.domain.MistakeAnalysis;
import com.oadetective.dto.AnalyzeSubmissionRequest;
import com.oadetective.dto.AnalyzerResponseDto;
import com.oadetective.dto.SubmissionViewDto;
import com.oadetective.repository.AssessmentSubmissionRepository;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SubmissionAnalysisService {

    private final AssessmentSubmissionRepository submissionRepository;
    private final AnalyzerClientService analyzerClient;
    private final TargetedPracticePlanService practicePlanService;
    private final SubmissionMapper mapper;

    public SubmissionAnalysisService(
            AssessmentSubmissionRepository submissionRepository,
            AnalyzerClientService analyzerClient,
            TargetedPracticePlanService practicePlanService,
            SubmissionMapper mapper) {
        this.submissionRepository = submissionRepository;
        this.analyzerClient = analyzerClient;
        this.practicePlanService = practicePlanService;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<SubmissionViewDto> listSubmissions(
            Long studentId, String category, String language, String topic, String verdict) {
        return submissionRepository.findByStudentIdOrderBySubmittedAtDesc(studentId).stream()
                .filter(s -> category == null || category.isBlank()
                        || (s.getAnalysis() != null && s.getAnalysis().getPrimaryCategory().name().equalsIgnoreCase(category)))
                .filter(s -> language == null || language.isBlank() || s.getLanguage().equalsIgnoreCase(language))
                .filter(s -> topic == null || topic.isBlank() || s.getTopic().toLowerCase(Locale.ROOT).contains(topic.toLowerCase(Locale.ROOT)))
                .filter(s -> verdict == null || verdict.isBlank() || s.getVerdict().equalsIgnoreCase(verdict))
                .map(mapper::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public SubmissionViewDto getSubmission(Long id) {
        AssessmentSubmission sub = submissionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Submission not found: " + id));
        return mapper.toDto(sub);
    }

    @Transactional
    public SubmissionViewDto submitAndAnalyze(AnalyzeSubmissionRequest req) {
        Long studentId = req.studentId() != null ? req.studentId() : 1L;

        AssessmentSubmission sub = new AssessmentSubmission();
        sub.setStudentId(studentId);
        sub.setTitle(req.title().trim());
        sub.setCompanyTag(req.companyTag() != null && !req.companyTag().isBlank() ? req.companyTag().trim() : "Practice OA");
        sub.setPlatform(req.platform() != null && !req.platform().isBlank() ? req.platform().trim() : "HackerRank");
        sub.setTopic(req.topic().trim());
        sub.setDifficulty(req.difficulty() != null && !req.difficulty().isBlank() ? req.difficulty().toUpperCase(Locale.ROOT) : "MEDIUM");
        sub.setLanguage(req.language().trim().toUpperCase(Locale.ROOT));
        sub.setProblemStatement(req.problemStatement().trim());
        sub.setConstraintsText(req.constraintsText() != null ? req.constraintsText().trim() : "1 <= n <= 10^5");
        sub.setExpectedComplexity(req.expectedComplexity() != null && !req.expectedComplexity().isBlank() ? req.expectedComplexity().trim() : "O(n)");
        sub.setSubmittedCode(req.submittedCode());
        sub.setVerdict(req.verdict().trim().toUpperCase(Locale.ROOT));
        sub.setPassedTests(req.passedTests());
        sub.setTotalTests(req.totalTests());
        sub.setRuntimeMs(req.runtimeMs());
        sub.setSubmittedAt(Instant.now());

        AssessmentSubmission saved = submissionRepository.save(sub);
        runAndPersistAnalysis(saved);
        practicePlanService.generateAndSavePlan(studentId);

        return mapper.toDto(saved);
    }

    @Transactional
    public SubmissionViewDto reanalyze(Long id) {
        AssessmentSubmission sub = submissionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Submission not found: " + id));
        runAndPersistAnalysis(sub);
        practicePlanService.generateAndSavePlan(sub.getStudentId());
        return mapper.toDto(sub);
    }

    @Transactional
    public void deleteSubmission(Long id) {
        AssessmentSubmission sub = submissionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Submission not found: " + id));
        Long studentId = sub.getStudentId();
        submissionRepository.delete(sub);
        submissionRepository.flush();
        practicePlanService.generateAndSavePlan(studentId);
    }

    public void runAndPersistAnalysis(AssessmentSubmission sub) {
        AnalyzerResponseDto result = analyzerClient.analyze(sub);
        MistakeAnalysis analysis = sub.getAnalysis();
        if (analysis == null) {
            analysis = new MistakeAnalysis();
            analysis.setSubmission(sub);
        }
        analysis.setPrimaryCategory(result.primary_category());
        analysis.setSecondaryCategory(result.secondary_category());
        analysis.setConfidenceScore(result.confidence_score());
        analysis.setDetectedComplexity(result.detected_complexity() != null ? result.detected_complexity() : "UNKNOWN");
        analysis.setRootCauseSummary(result.root_cause_summary());
        analysis.setLineAnnotationsJson(mapper.writeJson(result.line_annotations()));
        analysis.setFailingTestCasesJson(mapper.writeJson(result.failing_test_cases()));
        analysis.setStaticSignalsJson(mapper.writeJson(result.static_signals()));
        analysis.setSuggestedFix(result.suggested_fix());
        analysis.setAnalysisSource(result.analysis_source() != null ? result.analysis_source() : "AST_STATIC_ENGINE");
        analysis.setAnalyzedAt(Instant.now());
        sub.setAnalysis(analysis);
        submissionRepository.save(sub);
    }
}
