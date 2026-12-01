-- OA Detective — Initial Seed Dataset for MySQL 8.0
USE oa_detective;

INSERT INTO students (id, name, email, target_role)
VALUES (1, 'Alex Rivera', 'alex.rivera@university.edu', 'SWE New Grad')
ON DUPLICATE KEY UPDATE name = VALUES(name);

INSERT INTO assessment_submissions (
    id, student_id, title, company_tag, platform, topic, difficulty, language,
    problem_statement, constraints_text, expected_complexity, submitted_code,
    verdict, passed_tests, total_tests, runtime_ms, submitted_at
) VALUES
(
    1, 1, 'Subarray Sum Equals K', 'Stripe OA', 'HackerRank', 'Prefix Sum & Hashing', 'MEDIUM', 'PYTHON',
    'Given an integer array nums and an integer k, return the total number of subarrays whose sum equals to k.',
    '1 <= nums.length <= 10^5, -1000 <= nums[i] <= 1000, -10^7 <= k <= 10^7',
    'O(n)',
    'def subarray_sum(nums, k):\n    count = 0\n    for i in range(len(nums)):\n        curr = 0\n        for j in range(i, len(nums)):\n            curr += nums[j]\n            if curr == k:\n                count += 1\n    return count',
    'TIME_LIMIT_EXCEEDED', 7, 15, 2500, NOW() - INTERVAL 14 DAY
),
(
    2, 1, 'Longest Substring Without Repeating Characters', 'Amazon OA', 'CodeSignal', 'Sliding Window', 'MEDIUM', 'PYTHON',
    'Given a string s, find the length of the longest substring without repeating characters.',
    '0 <= s.length <= 5 * 10^4, ASCII characters',
    'O(n)',
    'def length_of_longest_substring(s):\n    seen = set()\n    left = 0\n    best = 1\n    for right in range(len(s)):\n        while s[right] in seen:\n            seen.remove(s[left])\n            left += 1\n        seen.add(s[right])\n        best = max(best, right - left + 1)\n    return best',
    'WRONG_ANSWER', 13, 15, 64, NOW() - INTERVAL 11 DAY
),
(
    3, 1, 'Binary Search Lower Bound', 'Google OA', 'HackerRank', 'Binary Search', 'MEDIUM', 'JAVA',
    'Given a sorted array of integers nums and target, return the first index >= target or -1.',
    '1 <= nums.length <= 10^5, -10^9 <= nums[i] <= 10^9',
    'O(log n)',
    'public class Solution {\n    public int lowerBound(int[] nums, int target) {\n        int left = 0, right = nums.length - 1;\n        while (left < right) {\n            int mid = (left + right) / 2;\n            if (nums[mid] <= target) {\n                left = mid + 1;\n            } else {\n                right = mid;\n            }\n        }\n        return nums[left] >= target ? left : -1;\n    }\n}',
    'WRONG_ANSWER', 9, 15, 42, NOW() - INTERVAL 9 DAY
),
(
    4, 1, 'Course Schedule Cycle Detection', 'Meta OA', 'CodeSignal', 'Graphs & BFS/DFS', 'MEDIUM', 'JAVA',
    'Determine if you can finish all numCourses given prerequisite pairs [a, b].',
    '1 <= numCourses <= 2000, 0 <= prerequisites.length <= 5000',
    'O(V + E)',
    'import java.util.*;\npublic class Solution {\n    public boolean canFinish(int numCourses, int[][] prerequisites) {\n        List<List<Integer>> graph = new ArrayList<>();\n        for (int i = 0; i < numCourses; i++) graph.add(new ArrayList<>());\n        // TODO: build indegree array and run Kahn topological BFS\n        return true;\n    }\n}',
    'WRONG_ANSWER', 3, 15, 18, NOW() - INTERVAL 7 DAY
),
(
    5, 1, 'Merge Overlapping Intervals', 'Databricks OA', 'HackerRank', 'Intervals & Sorting', 'MEDIUM', 'PYTHON',
    'Given an array of intervals, merge all overlapping intervals and return the non-overlapping intervals.',
    '1 <= intervals.length <= 10^4, 0 <= start <= end <= 10^4',
    'O(n log n)',
    'def merge_intervals(intervals):\n    intervals.sort()\n    res = [intervals[0]]\n    for start, end in intervals:\n        if start <= res[-1][1]:\n            res[-1][1] = end\n        else:\n            res.append([start, end])\n    return res',
    'WRONG_ANSWER', 10, 15, 51, NOW() - INTERVAL 5 DAY
),
(
    6, 1, 'Maximum Subarray Product', 'Uber OA', 'CodeSignal', 'Dynamic Programming', 'MEDIUM', 'JAVA',
    'Given an integer array nums, find a contiguous subarray that has the largest product.',
    '1 <= nums.length <= 2 * 10^4, -10 <= nums[i] <= 10',
    'O(n)',
    'public class Solution {\n    public int maxProduct(int[] nums) {\n        int best = nums[0];\n        for (int i = 0; i < nums.length; i++) {\n            int prod = 1;\n            for (int j = i; j < nums.length; j++) {\n                prod *= nums[j];\n                best = Math.max(best, prod);\n            }\n        }\n        return best;\n    }\n}',
    'TIME_LIMIT_EXCEEDED', 8, 15, 2200, NOW() - INTERVAL 3 DAY
)
ON DUPLICATE KEY UPDATE title = VALUES(title);
