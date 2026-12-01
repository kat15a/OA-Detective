package com.oadetective.service;

import com.oadetective.domain.AssessmentSubmission;
import com.oadetective.domain.MistakeCategory;
import com.oadetective.domain.Student;
import com.oadetective.dto.DashboardResponseDto;
import com.oadetective.dto.SubmissionViewDto;
import com.oadetective.repository.AssessmentSubmissionRepository;
import com.oadetective.repository.StudentRepository;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WeaknessAnalyticsService {

    private final StudentRepository studentRepository;
    private final AssessmentSubmissionRepository submissionRepository;
    private final SubmissionMapper mapper;

    public WeaknessAnalyticsService(
            StudentRepository studentRepository,
            AssessmentSubmissionRepository submissionRepository,
            SubmissionMapper mapper) {
        this.studentRepository = studentRepository;
        this.submissionRepository = submissionRepository;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public DashboardResponseDto getDashboard(Long studentId) {
        Student student = studentRepository.findById(studentId).orElseGet(() -> {
            Student s = new Student();
            s.setName("Alex Rivera");
            s.setTargetRole("SWE New Grad");
            return s;
        });

        List<AssessmentSubmission> submissions = submissionRepository.findByStudentIdOrderBySubmittedAtDesc(studentId);
        int total = submissions.size();

        double avgPassRate = submissions.stream()
                .mapToDouble(s -> s.getTotalTests() > 0 ? (100.0 * s.getPassedTests() / s.getTotalTests()) : 0.0)
                .average()
                .orElse(0.0);

        Map<MistakeCategory, List<AssessmentSubmission>> byCat = new EnumMap<>(MistakeCategory.class);
        for (MistakeCategory cat : MistakeCategory.values()) {
            byCat.put(cat, new ArrayList<>());
        }

        Map<String, Integer> languageCounts = new LinkedHashMap<>();
        Map<String, List<AssessmentSubmission>> byTopic = new LinkedHashMap<>();

        for (AssessmentSubmission s : submissions) {
            languageCounts.merge(s.getLanguage(), 1, Integer::sum);
            byTopic.computeIfAbsent(s.getTopic(), k -> new ArrayList<>()).add(s);
            if (s.getAnalysis() != null) {
                byCat.get(s.getAnalysis().getPrimaryCategory()).add(s);
            }
        }

        int analyzedTotal = (int) submissions.stream().filter(s -> s.getAnalysis() != null).count();

        List<DashboardResponseDto.CategoryStatDto> categoryBreakdown = new ArrayList<>();
        MistakeCategory topCategory = MistakeCategory.TIME_COMPLEXITY;
        int topCount = -1;

        for (MistakeCategory cat : MistakeCategory.values()) {
            List<AssessmentSubmission> group = byCat.get(cat);
            int count = group.size();
            if (count > topCount) {
                topCount = count;
                topCategory = cat;
            }
            double pct = analyzedTotal > 0 ? Math.round((1000.0 * count / analyzedTotal)) / 10.0 : 0.0;
            double avgConf = group.stream()
                    .mapToDouble(s -> s.getAnalysis().getConfidenceScore())
                    .average()
                    .orElse(0.0);
            categoryBreakdown.add(new DashboardResponseDto.CategoryStatDto(
                    cat.name(),
                    cat.getDisplayName(),
                    cat.getDescription(),
                    count,
                    pct,
                    Math.round(avgConf * 100.0) / 100.0
            ));
        }

        List<DashboardResponseDto.TopicWeaknessDto> topicMatrix = new ArrayList<>();
        for (Map.Entry<String, List<AssessmentSubmission>> entry : byTopic.entrySet()) {
            List<AssessmentSubmission> group = entry.getValue();
            Map<String, Integer> catCounts = new LinkedHashMap<>();
            for (MistakeCategory cat : MistakeCategory.values()) {
                catCounts.put(cat.name(), 0);
            }
            for (AssessmentSubmission s : group) {
                if (s.getAnalysis() != null) {
                    String catName = s.getAnalysis().getPrimaryCategory().name();
                    catCounts.merge(catName, 1, Integer::sum);
                }
            }
            String dominant = catCounts.entrySet().stream()
                    .max(Map.Entry.comparingByValue())
                    .map(Map.Entry::getKey)
                    .orElse(MistakeCategory.LOGIC_ERROR.name());
            double topicPassRate = group.stream()
                    .mapToDouble(s -> s.getTotalTests() > 0 ? (100.0 * s.getPassedTests() / s.getTotalTests()) : 0.0)
                    .average()
                    .orElse(0.0);
            topicMatrix.add(new DashboardResponseDto.TopicWeaknessDto(
                    entry.getKey(),
                    group.size(),
                    Math.round(topicPassRate * 10.0) / 10.0,
                    dominant,
                    catCounts
            ));
        }

        List<AssessmentSubmission> chronological = new ArrayList<>(submissions);
        Collections.reverse(chronological);
        List<DashboardResponseDto.TrendPointDto> trend = chronological.stream()
                .map(s -> new DashboardResponseDto.TrendPointDto(
                        s.getId(),
                        s.getTitle(),
                        s.getCompanyTag(),
                        s.getTotalTests() > 0 ? Math.round(1000.0 * s.getPassedTests() / s.getTotalTests()) / 10.0 : 0.0,
                        s.getAnalysis() != null ? s.getAnalysis().getPrimaryCategory().name() : "UNANALYZED",
                        s.getSubmittedAt().toString()
                ))
                .toList();

        List<SubmissionViewDto> recent = submissions.stream().limit(6).map(mapper::toDto).toList();

        return new DashboardResponseDto(
                student.getName(),
                student.getTargetRole(),
                total,
                Math.round(avgPassRate * 10.0) / 10.0,
                topCategory.name(),
                topCategory.getDisplayName(),
                categoryBreakdown,
                topicMatrix,
                languageCounts,
                trend,
                recent
        );
    }
}
