export const CATEGORY_META = {
  TIME_COMPLEXITY: {
    label: "Time Complexity",
    short: "Complexity",
    color: "#f59e0b",
    bg: "rgba(245, 158, 11, 0.14)",
    border: "rgba(245, 158, 11, 0.42)",
    description: "Nested loops, unmemoized recursion, or O(n) operations inside loops causing TLE.",
  },
  EDGE_CASE: {
    label: "Edge Cases",
    short: "Edge Case",
    color: "#a78bfa",
    bg: "rgba(167, 139, 250, 0.14)",
    border: "rgba(167, 139, 250, 0.42)",
    description: "Missing empty/single-element guards, overflow, negative numbers, or duplicate traps.",
  },
  LOGIC_ERROR: {
    label: "Logic Errors",
    short: "Logic Error",
    color: "#f43f5e",
    bg: "rgba(244, 63, 94, 0.14)",
    border: "rgba(244, 63, 94, 0.42)",
    description: "Incorrect greedy/DP transitions, broken invariants, or wrong comparison operators.",
  },
  IMPLEMENTATION_BUG: {
    label: "Implementation Bugs",
    short: "Impl Bug",
    color: "#06b6d4",
    bg: "rgba(6, 182, 212, 0.14)",
    border: "rgba(6, 182, 212, 0.42)",
    description: "Off-by-one bounds, Java String '==', infinite loops, or mutable default args.",
  },
  INCOMPLETE_SOLUTION: {
    label: "Incomplete Solutions",
    short: "Incomplete",
    color: "#eab308",
    bg: "rgba(234, 179, 8, 0.14)",
    border: "rgba(234, 179, 8, 0.42)",
    description: "Unfinished TODO/pass stubs, hardcoded return values, or skipped branches.",
  },
};

export const VERDICT_META = {
  TIME_LIMIT_EXCEEDED: { label: "TLE", color: "#f59e0b" },
  WRONG_ANSWER: { label: "Wrong Answer", color: "#f43f5e" },
  RUNTIME_ERROR: { label: "Runtime Error", color: "#06b6d4" },
  COMPILATION_ERROR: { label: "Compile Error", color: "#fb7185" },
  ACCEPTED: { label: "Accepted", color: "#22c55e" },
};

export const SUBMISSION_PRESETS = [
  {
    name: "Python • TLE (Time Complexity)",
    data: {
      title: "Two Sum Count Pairs",
      companyTag: "Atlassian OA",
      platform: "HackerRank",
      topic: "Hashing & Prefix Sum",
      difficulty: "MEDIUM",
      language: "PYTHON",
      problemStatement: "Count pairs (i, j) with i < j where nums[i] + nums[j] == target.",
      constraintsText: "1 <= nums.length <= 10^5, -10^9 <= nums[i] <= 10^9",
      expectedComplexity: "O(n)",
      verdict: "TIME_LIMIT_EXCEEDED",
      passedTests: 6,
      totalTests: 15,
      runtimeMs: 2450,
      submittedCode: `def count_pairs(nums, target):
    ans = 0
    for i in range(len(nums)):
        for j in range(i + 1, len(nums)):
            if nums[i] + nums[j] == target:
                ans += 1
    return ans`,
    },
  },
  {
    name: "Python • Empty Input (Edge Case)",
    data: {
      title: "Max Consecutive Ones",
      companyTag: "Snowflake OA",
      platform: "CodeSignal",
      topic: "Sliding Window",
      difficulty: "EASY",
      language: "PYTHON",
      problemStatement: "Given a binary array nums, return the maximum number of consecutive 1s.",
      constraintsText: "0 <= nums.length <= 10^5",
      expectedComplexity: "O(n)",
      verdict: "WRONG_ANSWER",
      passedTests: 13,
      totalTests: 15,
      runtimeMs: 48,
      submittedCode: `def find_max_ones(nums):
    best = 1
    streak = 0
    first = nums[0]
    for x in nums:
        if x == 1:
            streak += 1
            best = max(best, streak)
        else:
            streak = 0
    return best`,
    },
  },
  {
    name: "Java • Lower Bound (Logic Error)",
    data: {
      title: "First Version Failing Check",
      companyTag: "LinkedIn OA",
      platform: "HackerRank",
      topic: "Binary Search",
      difficulty: "MEDIUM",
      language: "JAVA",
      problemStatement: "Return the smallest index where nums[idx] >= target, or -1 if none exists.",
      constraintsText: "1 <= nums.length <= 10^5, -10^9 <= nums[i] <= 10^9",
      expectedComplexity: "O(log n)",
      verdict: "WRONG_ANSWER",
      passedTests: 9,
      totalTests: 15,
      runtimeMs: 39,
      submittedCode: `public class Solution {
    public int firstAtLeast(int[] nums, int target) {
        int left = 0, right = nums.length - 1;
        while (left < right) {
            int mid = (left + right) / 2;
            if (nums[mid] <= target) {
                left = mid + 1;
            } else {
                right = mid;
            }
        }
        return nums[left] >= target ? left : -1;
    }
}`,
    },
  },
  {
    name: "Java • Bounds & String == (Impl Bug)",
    data: {
      title: "Event Log Terminator",
      companyTag: "DoorDash OA",
      platform: "CodeSignal",
      topic: "Strings & Parsing",
      difficulty: "EASY",
      language: "JAVA",
      problemStatement: "Return true if any command in logs equals HALT.",
      constraintsText: "1 <= logs.length <= 10^4",
      expectedComplexity: "O(n)",
      verdict: "RUNTIME_ERROR",
      passedTests: 2,
      totalTests: 15,
      runtimeMs: 22,
      submittedCode: `public class Solution {
    public boolean hasHalt(String[] logs) {
        for (int i = 0; i <= logs.length; i++) {
            if (logs[i] == "HALT") {
                return true;
            }
        }
        return false;
    }
}`,
    },
  },
  {
    name: "Python • Stubbed Helper (Incomplete)",
    data: {
      title: "Shortest Path in Weighted DAG",
      companyTag: "Palantir OA",
      platform: "HackerRank",
      topic: "Graphs & Shortest Path",
      difficulty: "HARD",
      language: "PYTHON",
      problemStatement: "Find the shortest path from node 0 to n-1 in a weighted DAG.",
      constraintsText: "1 <= n <= 10^4, 0 <= edges.length <= 5 * 10^4",
      expectedComplexity: "O(V + E)",
      verdict: "WRONG_ANSWER",
      passedTests: 1,
      totalTests: 15,
      runtimeMs: 14,
      submittedCode: `def shortest_dag_path(n, edges):
    adj = [[] for _ in range(n)]
    for u, v, w in edges:
        adj[u].append((v, w))
    # TODO: topological sort and relax edges
    pass`,
    },
  },
];
