package com.oadetective.config;

import com.oadetective.domain.AssessmentSubmission;
import com.oadetective.domain.Student;
import com.oadetective.repository.AssessmentSubmissionRepository;
import com.oadetective.repository.StudentRepository;
import com.oadetective.service.SubmissionAnalysisService;
import com.oadetective.service.TargetedPracticePlanService;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DataSeeder implements CommandLineRunner {

    private final StudentRepository studentRepository;
    private final AssessmentSubmissionRepository submissionRepository;
    private final SubmissionAnalysisService analysisService;
    private final TargetedPracticePlanService planService;

    public DataSeeder(
            StudentRepository studentRepository,
            AssessmentSubmissionRepository submissionRepository,
            SubmissionAnalysisService analysisService,
            TargetedPracticePlanService planService) {
        this.studentRepository = studentRepository;
        this.submissionRepository = submissionRepository;
        this.analysisService = analysisService;
        this.planService = planService;
    }

    @Override
    public void run(String... args) {
        Student student = studentRepository.findById(1L).orElseGet(() -> {
            Student s = new Student();
            s.setName("Alex Rivera");
            s.setEmail("alex.rivera@university.edu");
            s.setTargetRole("SWE New Grad");
            return studentRepository.save(s);
        });

        if (submissionRepository.countByStudentId(student.getId()) > 0) {
            return;
        }

        Instant now = Instant.now();
        List<AssessmentSubmission> seeds = List.of(
                build(student.getId(), "Subarray Sum Equals K", "Stripe OA", "HackerRank", "Prefix Sum & Hashing", "MEDIUM", "PYTHON",
                        "Given an integer array nums and an integer k, return the total number of subarrays whose sum equals k.",
                        "1 <= nums.length <= 10^5, -1000 <= nums[i] <= 1000", "O(n)",
                        "def subarray_sum(nums, k):\n    count = 0\n    for i in range(len(nums)):\n        curr = 0\n        for j in range(i, len(nums)):\n            curr += nums[j]\n            if curr == k:\n                count += 1\n    return count",
                        "TIME_LIMIT_EXCEEDED", 7, 15, 2500, now.minus(14, ChronoUnit.DAYS)),

                build(student.getId(), "Longest Substring Without Repeating Characters", "Amazon OA", "CodeSignal", "Sliding Window", "MEDIUM", "PYTHON",
                        "Given a string s, find the length of the longest substring without repeating characters.",
                        "0 <= s.length <= 5 * 10^4, ASCII characters", "O(n)",
                        "def length_of_longest_substring(s):\n    seen = set()\n    left = 0\n    best = 1\n    for right in range(len(s)):\n        while s[right] in seen:\n            seen.remove(s[left])\n            left += 1\n        seen.add(s[right])\n        best = max(best, right - left + 1)\n    return best",
                        "WRONG_ANSWER", 13, 15, 64, now.minus(12, ChronoUnit.DAYS)),

                build(student.getId(), "Binary Search Lower Bound", "Google OA", "HackerRank", "Binary Search", "MEDIUM", "JAVA",
                        "Given a sorted array of integers nums and target, return the first index >= target or -1.",
                        "1 <= nums.length <= 10^5, -10^9 <= nums[i] <= 10^9", "O(log n)",
                        "public class Solution {\n    public int lowerBound(int[] nums, int target) {\n        int left = 0, right = nums.length - 1;\n        while (left < right) {\n            int mid = (left + right) / 2;\n            if (nums[mid] <= target) {\n                left = mid + 1;\n            } else {\n                right = mid;\n            }\n        }\n        return nums[left] >= target ? left : -1;\n    }\n}",
                        "WRONG_ANSWER", 9, 15, 42, now.minus(10, ChronoUnit.DAYS)),

                build(student.getId(), "Course Schedule Cycle Detection", "Meta OA", "CodeSignal", "Graphs & BFS", "MEDIUM", "JAVA",
                        "Determine if you can finish all numCourses given prerequisite pairs [a, b].",
                        "1 <= numCourses <= 2000, 0 <= prerequisites.length <= 5000", "O(V + E)",
                        "import java.util.*;\npublic class Solution {\n    public boolean canFinish(int numCourses, int[][] prerequisites) {\n        List<List<Integer>> graph = new ArrayList<>();\n        for (int i = 0; i < numCourses; i++) graph.add(new ArrayList<>());\n        // TODO: build indegree array and run Kahn topological BFS\n        return true;\n    }\n}",
                        "WRONG_ANSWER", 3, 15, 18, now.minus(8, ChronoUnit.DAYS)),

                build(student.getId(), "Merge Overlapping Intervals", "Databricks OA", "HackerRank", "Intervals & Sorting", "MEDIUM", "PYTHON",
                        "Given an array of intervals, merge all overlapping intervals and return non-overlapping intervals.",
                        "1 <= intervals.length <= 10^4, 0 <= start <= end <= 10^4", "O(n log n)",
                        "def merge_intervals(intervals):\n    if not intervals:\n        return []\n    intervals.sort()\n    res = [intervals[0]]\n    for start, end in intervals:\n        if start <= res[-1][1]:\n            res[-1][1] = end\n        else:\n            res.append([start, end])\n    return res",
                        "WRONG_ANSWER", 10, 15, 51, now.minus(6, ChronoUnit.DAYS)),

                build(student.getId(), "Maximum Subarray Product", "Uber OA", "CodeSignal", "Dynamic Programming", "MEDIUM", "JAVA",
                        "Given an integer array nums, find a contiguous subarray that has the largest product.",
                        "1 <= nums.length <= 2 * 10^4, -10 <= nums[i] <= 10", "O(n)",
                        "public class Solution {\n    public int maxProduct(int[] nums) {\n        int best = nums[0];\n        for (int i = 0; i < nums.length; i++) {\n            int prod = 1;\n            for (int j = i; j < nums.length; j++) {\n                prod *= nums[j];\n                best = Math.max(best, prod);\n            }\n        }\n        return best;\n    }\n}",
                        "TIME_LIMIT_EXCEEDED", 8, 15, 2200, now.minus(4, ChronoUnit.DAYS)),

                build(student.getId(), "Command Log Parser", "Roblox OA", "CodeSignal", "Strings & Parsing", "EASY", "JAVA",
                        "Count how many consecutive command pairs terminate with STOP.",
                        "1 <= words.length <= 10^4", "O(n)",
                        "public class Solution {\n    public int countStopPairs(String[] words) {\n        int hits = 0;\n        for (int i = 0; i <= words.length; i++) {\n            if (words[i] == \"STOP\") {\n                hits++;\n            }\n        }\n        return hits;\n    }\n}",
                        "RUNTIME_ERROR", 2, 15, 19, now.minus(2, ChronoUnit.DAYS)),

                build(student.getId(), "3Sum Closest", "Bloomberg OA", "HackerRank", "Two Pointers", "MEDIUM", "PYTHON",
                        "Given an integer array nums and target, find three integers such that the sum is closest to target.",
                        "3 <= nums.length <= 10^4, -1000 <= nums[i] <= 1000", "O(n^2)",
                        "def three_sum_closest(nums, target):\n    nums.sort()\n    best = nums[0] + nums[1] + nums[2]\n    for i in range(len(nums) - 2):\n        for j in range(i + 1, len(nums) - 1):\n            for k in range(j + 1, len(nums)):\n                s = nums[i] + nums[j] + nums[k]\n                if abs(s - target) < abs(best - target):\n                    best = s\n    return best",
                        "TIME_LIMIT_EXCEEDED", 6, 15, 2400, now.minus(1, ChronoUnit.DAYS))
        );

        for (AssessmentSubmission s : seeds) {
            AssessmentSubmission saved = submissionRepository.save(s);
            analysisService.runAndPersistAnalysis(saved);
        }
        planService.generateAndSavePlan(student.getId());
    }

    private AssessmentSubmission build(
            Long studentId, String title, String company, String platform, String topic, String diff,
            String lang, String problem, String constraints, String expected, String code,
            String verdict, int passed, int total, Integer runtimeMs, Instant submittedAt) {
        AssessmentSubmission s = new AssessmentSubmission();
        s.setStudentId(studentId);
        s.setTitle(title);
        s.setCompanyTag(company);
        s.setPlatform(platform);
        s.setTopic(topic);
        s.setDifficulty(diff);
        s.setLanguage(lang);
        s.setProblemStatement(problem);
        s.setConstraintsText(constraints);
        s.setExpectedComplexity(expected);
        s.setSubmittedCode(code);
        s.setVerdict(verdict);
        s.setPassedTests(passed);
        s.setTotalTests(total);
        s.setRuntimeMs(runtimeMs);
        s.setSubmittedAt(submittedAt);
        return s;
    }
}
