package com.oadetective.service;

import com.oadetective.domain.*;
import com.oadetective.dto.PracticePlanDto;
import com.oadetective.repository.AssessmentSubmissionRepository;
import com.oadetective.repository.PracticePlanItemRepository;
import com.oadetective.repository.PracticePlanRepository;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TargetedPracticePlanService {

    private final AssessmentSubmissionRepository submissionRepository;
    private final PracticePlanRepository practicePlanRepository;
    private final PracticePlanItemRepository practicePlanItemRepository;
    private final SubmissionMapper mapper;

    public TargetedPracticePlanService(
            AssessmentSubmissionRepository submissionRepository,
            PracticePlanRepository practicePlanRepository,
            PracticePlanItemRepository practicePlanItemRepository,
            SubmissionMapper mapper) {
        this.submissionRepository = submissionRepository;
        this.practicePlanRepository = practicePlanRepository;
        this.practicePlanItemRepository = practicePlanItemRepository;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public PracticePlanDto getLatestOrGenerate(Long studentId) {
        Optional<PracticePlan> existing = practicePlanRepository.findTopByStudentIdOrderByGeneratedAtDesc(studentId);
        if (existing.isPresent()) {
            return toDto(existing.get());
        }
        return generateAndSavePlan(studentId);
    }

    @Transactional
    public PracticePlanDto generateAndSavePlan(Long studentId) {
        List<AssessmentSubmission> submissions = submissionRepository.findByStudentIdOrderBySubmittedAtDesc(studentId);
        List<AssessmentSubmission> analyzed = submissions.stream()
                .filter(s -> s.getAnalysis() != null)
                .toList();

        practicePlanRepository.deleteByStudentId(studentId);
        practicePlanRepository.flush();

        PracticePlan plan = new PracticePlan();
        plan.setStudentId(studentId);
        plan.setTotalAssessmentsAnalyzed(analyzed.size());
        plan.setGeneratedAt(Instant.now());

        if (analyzed.isEmpty()) {
            plan.setTitle("Starter OA Readiness Plan");
            plan.setFocusSummary("Submit your first coding assessment to unlock recurring-mistake diagnostics.");
            PracticePlan saved = practicePlanRepository.save(plan);
            return toDto(saved);
        }

        // Aggregate recurrence by MistakeCategory with recency weighting & topic tracking
        Map<MistakeCategory, List<AssessmentSubmission>> byCategory = new EnumMap<>(MistakeCategory.class);
        for (int i = 0; i < analyzed.size(); i++) {
            AssessmentSubmission sub = analyzed.get(i);
            MistakeCategory primary = sub.getAnalysis().getPrimaryCategory();
            byCategory.computeIfAbsent(primary, k -> new ArrayList<>()).add(sub);
            if (sub.getAnalysis().getSecondaryCategory() != null) {
                byCategory.computeIfAbsent(sub.getAnalysis().getSecondaryCategory(), k -> new ArrayList<>()).add(sub);
            }
        }

        record ScoredCluster(MistakeCategory category, String topTopic, int count, double score, List<String> failedTitles) {}

        List<ScoredCluster> clusters = new ArrayList<>();
        for (Map.Entry<MistakeCategory, List<AssessmentSubmission>> entry : byCategory.entrySet()) {
            MistakeCategory cat = entry.getKey();
            List<AssessmentSubmission> group = entry.getValue();
            double score = 0.0;
            Map<String, Integer> topicCounts = new HashMap<>();
            List<String> titles = new ArrayList<>();
            for (AssessmentSubmission s : group) {
                boolean isPrimary = s.getAnalysis().getPrimaryCategory() == cat;
                double failSeverity = s.getTotalTests() > 0
                        ? 1.0 - ((double) s.getPassedTests() / s.getTotalTests())
                        : 0.5;
                score += (isPrimary ? 2.0 : 0.8) + failSeverity;
                topicCounts.merge(s.getTopic(), 1, Integer::sum);
                if (!titles.contains(s.getTitle())) {
                    titles.add(s.getTitle());
                }
            }
            String dominantTopic = topicCounts.entrySet().stream()
                    .max(Map.Entry.comparingByValue())
                    .map(Map.Entry::getKey)
                    .orElse("Algorithms");
            clusters.add(new ScoredCluster(cat, dominantTopic, group.size(), score, titles));
        }

        clusters.sort((a, b) -> Double.compare(b.score(), a.score()));

        ScoredCluster top = clusters.get(0);
        plan.setTitle("Targeted OA Recovery Plan — Focus: " + top.category().getDisplayName());
        plan.setFocusSummary(String.format(
                "Analyzed %d OA submissions. Your #1 recurring blocker is %s (%d occurrences, concentrated in %s). "
                        + "Complete the top %d prioritized drills below before your next assessment.",
                analyzed.size(),
                top.category().getDisplayName(),
                top.count(),
                top.topTopic(),
                Math.min(5, clusters.size())
        ));

        int rank = 1;
        for (ScoredCluster cluster : clusters) {
            PracticePlanItem item = buildPlanItem(plan, cluster.category(), cluster.topTopic(), rank++, cluster.count(), cluster.score(), cluster.failedTitles());
            plan.getItems().add(item);
        }

        PracticePlan saved = practicePlanRepository.save(plan);
        return toDto(saved);
    }

    @Transactional
    public PracticePlanDto.PracticeItemDto updateItemStatus(Long itemId, PlanItemStatus status) {
        PracticePlanItem item = practicePlanItemRepository.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Practice plan item not found: " + itemId));
        item.setStatus(status);
        item.setCompletedAt(status == PlanItemStatus.COMPLETED ? Instant.now() : null);
        PracticePlanItem saved = practicePlanItemRepository.save(item);
        return toItemDto(saved);
    }

    private PracticePlanItem buildPlanItem(
            PracticePlan plan,
            MistakeCategory category,
            String topic,
            int rank,
            int recurrenceCount,
            double score,
            List<String> failedTitles) {
        PracticePlanItem item = new PracticePlanItem();
        item.setPlan(plan);
        item.setWeaknessCategory(category);
        item.setTopic(topic);
        item.setPriorityRank(rank);
        item.setRecurrenceCount(recurrenceCount);
        item.setPriorityScore(Math.round(score * 100.0) / 100.0);
        item.setStatus(PlanItemStatus.PENDING);

        String sampleCases = String.join(", ", failedTitles.stream().limit(2).toList());

        switch (category) {
            case TIME_COMPLEXITY -> {
                item.setDrillTitle("Complexity Budget & Optimal State Compression (" + topic + ")");
                item.setRationale("Detected " + recurrenceCount + " submission(s) failing TLE or exceeding optimal Big-O (e.g., " + sampleCases + "). Practice converting O(n^2) scans into O(n) hash/prefix/sliding state.");
                item.setChecklistJson(mapper.writeJson(List.of(
                        "Read constraints first: n >= 10^5 strictly requires O(n) or O(n log n).",
                        "Eliminate nested loops over pairs; ask what state a HashMap or running prefix tracks.",
                        "Avoid list.remove(0), list membership checks, and sorting inside loops.",
                        "Verify recursion has memoization or bottom-up DP transition."
                )));
                item.setRecommendedProblemsJson(mapper.writeJson(List.of(
                        Map.of("title", "Subarray Sum Equals K", "difficulty", "MEDIUM", "target", "O(n) Prefix Sum + Map", "trap", "Negative numbers break sliding window; use prefix map"),
                        Map.of("title", "Maximum Product Subarray", "difficulty", "MEDIUM", "target", "O(n) Running Min/Max", "trap", "Track both currMin and currMax because negatives flip sign"),
                        Map.of("title", "Longest Consecutive Sequence", "difficulty", "MEDIUM", "target", "O(n) HashSet Start Probe", "trap", "Only start counting when (num - 1) is absent")
                )));
            }
            case EDGE_CASE -> {
                item.setDrillTitle("Boundary & Adversarial Input Hardening (" + topic + ")");
                item.setRationale("Detected " + recurrenceCount + " submission(s) passing most tests but failing edge inputs (e.g., " + sampleCases + "). Build a zero-defect pre-submit boundary routine.");
                item.setChecklistJson(mapper.writeJson(List.of(
                        "Test n = 0 (empty input) and n = 1 (single element) before submitting.",
                        "Never initialize answer accumulators to 1 when empty input should return 0.",
                        "Use mid = left + (right - left) / 2 and 64-bit long in Java when values hit 10^9.",
                        "Verify behavior with all-negative, all-duplicate, and already-sorted inputs."
                )));
                item.setRecommendedProblemsJson(mapper.writeJson(List.of(
                        Map.of("title", "Longest Substring Without Repeating Characters", "difficulty", "MEDIUM", "target", "Empty & Single-Char Guards", "trap", "Initialize best = 0, not 1"),
                        Map.of("title", "Find First and Last Position of Element", "difficulty", "MEDIUM", "target", "Empty Array & Missing Target", "trap", "Return [-1, -1] cleanly on empty nums"),
                        Map.of("title", "3Sum", "difficulty", "MEDIUM", "target", "Duplicate Skipping", "trap", "Skip duplicate i, left, and right pointers")
                )));
            }
            case LOGIC_ERROR -> {
                item.setDrillTitle("Invariant Proof & State Transition Drill (" + topic + ")");
                item.setRationale("Detected " + recurrenceCount + " case(s) where core logic or comparator conditions broke invariants (e.g., " + sampleCases + ").");
                item.setChecklistJson(mapper.writeJson(List.of(
                        "State the loop invariant in one sentence before coding.",
                        "Dry-run nested/overlapping cases (e.g. [1, 10] followed by [2, 5]) on paper.",
                        "Verify strict vs non-strict inequalities (< vs <=) in binary search & greedy checks.",
                        "Check whether greedy overwrite needs max()/min() preservation."
                )));
                item.setRecommendedProblemsJson(mapper.writeJson(List.of(
                        Map.of("title", "Merge Intervals", "difficulty", "MEDIUM", "target", "Max-End Preservation", "trap", "Use res[-1][1] = max(res[-1][1], end)"),
                        Map.of("title", "Search Insert Position / Lower Bound", "difficulty", "EASY", "target", "Monotonic Predicate", "trap", "Check nums[mid] < target vs <= target"),
                        Map.of("title", "Jump Game II", "difficulty", "MEDIUM", "target", "BFS Layer Boundary", "trap", "Update farthest before incrementing jumps at layer end")
                )));
            }
            case IMPLEMENTATION_BUG -> {
                item.setDrillTitle("Language Pitfalls & Index Safety Lab (" + topic + ")");
                item.setRationale("Detected " + recurrenceCount + " submission(s) with off-by-one bounds, reference equality, or infinite loop patterns (e.g., " + sampleCases + ").");
                item.setChecklistJson(mapper.writeJson(List.of(
                        "Check every array access i + 1 has loop bound i < n - 1.",
                        "In Java, always use .equals() for Strings/boxed Integers, never ==.",
                        "In Python, never use mutable default parameters ([], {}) and avoid mutating iterated lists.",
                        "Trace 2-element binary search ranges to confirm left/right strictly shrink."
                )));
                item.setRecommendedProblemsJson(mapper.writeJson(List.of(
                        Map.of("title", "Koko Eating Bananas", "difficulty", "MEDIUM", "target", "Safe Binary Search Bounds", "trap", "Use long for total hours and strict mid shrinkage"),
                        Map.of("title", "Valid Anagram / Group Anagrams", "difficulty", "MEDIUM", "target", "Java String Equality & Keys", "trap", "Use Arrays.toString or char freq key cleanly"),
                        Map.of("title", "Rotate Array", "difficulty", "MEDIUM", "target", "In-Place Reverse Bounds", "trap", "Normalize k = k % n before slicing/reversing")
                )));
            }
            case INCOMPLETE_SOLUTION -> {
                item.setDrillTitle("OA Time-Boxing & Core Template Mastery (" + topic + ")");
                item.setRationale("Detected " + recurrenceCount + " incomplete/stubbed submission(s) with TODOs or placeholder returns (e.g., " + sampleCases + ").");
                item.setChecklistJson(mapper.writeJson(List.of(
                        "Spend first 5 mins designing data structures, then code end-to-end skeleton immediately.",
                        "Memorize clean 15-line templates for BFS/Kahn Topological Sort, Union-Find, and Backtracking.",
                        "Never leave TODO/pass branches inside helper functions before running custom tests.",
                        "Practice 35-minute timed OA sprints to eliminate unfinished final questions."
                )));
                item.setRecommendedProblemsJson(mapper.writeJson(List.of(
                        Map.of("title", "Course Schedule", "difficulty", "MEDIUM", "target", "20-min Kahn BFS Template", "trap", "Track visitedCount == numCourses for cycle check"),
                        Map.of("title", "Number of Islands", "difficulty", "MEDIUM", "target", "Complete Grid BFS/DFS", "trap", "Mark visited upon enqueue, not dequeue"),
                        Map.of("title", "Word Break", "difficulty", "MEDIUM", "target", "Bottom-Up DP Completion", "trap", "Remember dp[0] = true base case")
                )));
            }
        }
        return item;
    }

    private PracticePlanDto toDto(PracticePlan plan) {
        List<PracticePlanDto.PracticeItemDto> items = plan.getItems().stream()
                .map(this::toItemDto)
                .collect(Collectors.toList());
        int completed = (int) items.stream().filter(i -> "COMPLETED".equals(i.status())).count();
        return new PracticePlanDto(
                plan.getId(),
                plan.getStudentId(),
                plan.getTitle(),
                plan.getFocusSummary(),
                plan.getTotalAssessmentsAnalyzed(),
                plan.getGeneratedAt(),
                completed,
                items.size(),
                items
        );
    }

    private PracticePlanDto.PracticeItemDto toItemDto(PracticePlanItem item) {
        return new PracticePlanDto.PracticeItemDto(
                item.getId(),
                item.getWeaknessCategory().name(),
                item.getWeaknessCategory().getDisplayName(),
                item.getTopic(),
                item.getPriorityRank(),
                item.getRecurrenceCount(),
                item.getPriorityScore(),
                item.getDrillTitle(),
                item.getRationale(),
                mapper.readListString(item.getChecklistJson()),
                mapper.readListMap(item.getRecommendedProblemsJson()),
                item.getStatus().name(),
                item.getCompletedAt()
        );
    }
}
