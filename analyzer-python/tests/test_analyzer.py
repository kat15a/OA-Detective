import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

from analyzer.service import analyze_submission
from app import app


class AnalyzerTests(unittest.TestCase):
    def test_python_time_complexity_nested_loop(self):
        result = analyze_submission(
            {
                "title": "Subarray Sum Equals K",
                "topic": "Prefix Sum",
                "language": "PYTHON",
                "constraints_text": "1 <= nums.length <= 10^5",
                "expected_complexity": "O(n)",
                "verdict": "TIME_LIMIT_EXCEEDED",
                "passed_tests": 7,
                "total_tests": 15,
                "submitted_code": (
                    "def subarray_sum(nums, k):\n"
                    "    count = 0\n"
                    "    for i in range(len(nums)):\n"
                    "        curr = 0\n"
                    "        for j in range(i, len(nums)):\n"
                    "            curr += nums[j]\n"
                    "            if curr == k:\n"
                    "                count += 1\n"
                    "    return count\n"
                ),
            }
        )
        self.assertEqual(result["primary_category"], "TIME_COMPLEXITY")
        self.assertEqual(result["detected_complexity"], "O(n^2)")
        self.assertTrue(any(a["line"] == 5 for a in result["line_annotations"]))

    def test_python_edge_case_non_zero_init_sliding_window(self):
        result = analyze_submission(
            {
                "title": "Longest Substring Without Repeating Characters",
                "topic": "Sliding Window",
                "language": "PYTHON",
                "constraints_text": "0 <= s.length <= 50000",
                "expected_complexity": "O(n)",
                "verdict": "WRONG_ANSWER",
                "passed_tests": 13,
                "total_tests": 15,
                "submitted_code": (
                    "def length_of_longest_substring(s):\n"
                    "    seen = set()\n"
                    "    left = 0\n"
                    "    best = 1\n"
                    "    for right in range(len(s)):\n"
                    "        while s[right] in seen:\n"
                    "            seen.remove(s[left])\n"
                    "            left += 1\n"
                    "        seen.add(s[right])\n"
                    "        best = max(best, right - left + 1)\n"
                    "    return best\n"
                ),
            }
        )
        self.assertEqual(result["primary_category"], "EDGE_CASE")
        self.assertEqual(result["detected_complexity"], "O(n)")

    def test_python_logic_error_interval_overwrite(self):
        result = analyze_submission(
            {
                "title": "Merge Intervals",
                "topic": "Intervals",
                "language": "PYTHON",
                "constraints_text": "1 <= intervals.length <= 10^4",
                "expected_complexity": "O(n log n)",
                "verdict": "WRONG_ANSWER",
                "passed_tests": 10,
                "total_tests": 15,
                "submitted_code": (
                    "def merge_intervals(intervals):\n"
                    "    if not intervals:\n"
                    "        return []\n"
                    "    intervals.sort()\n"
                    "    res = [intervals[0]]\n"
                    "    for start, end in intervals:\n"
                    "        if start <= res[-1][1]:\n"
                    "            res[-1][1] = end\n"
                    "        else:\n"
                    "            res.append([start, end])\n"
                    "    return res\n"
                ),
            }
        )
        self.assertEqual(result["primary_category"], "LOGIC_ERROR")

    def test_java_incomplete_solution_todo(self):
        result = analyze_submission(
            {
                "title": "Course Schedule",
                "topic": "Graphs",
                "language": "JAVA",
                "constraints_text": "1 <= numCourses <= 2000",
                "expected_complexity": "O(V + E)",
                "verdict": "WRONG_ANSWER",
                "passed_tests": 3,
                "total_tests": 15,
                "submitted_code": (
                    "import java.util.*;\n"
                    "public class Solution {\n"
                    "    public boolean canFinish(int numCourses, int[][] prerequisites) {\n"
                    "        // TODO: run topological sort\n"
                    "        return true;\n"
                    "    }\n"
                    "}\n"
                ),
            }
        )
        self.assertEqual(result["primary_category"], "INCOMPLETE_SOLUTION")

    def test_java_implementation_bug_string_equals_and_bounds(self):
        result = analyze_submission(
            {
                "title": "Word Match",
                "topic": "Strings",
                "language": "JAVA",
                "constraints_text": "1 <= n <= 1000",
                "expected_complexity": "O(n)",
                "verdict": "RUNTIME_ERROR",
                "passed_tests": 2,
                "total_tests": 15,
                "submitted_code": (
                    "public class Solution {\n"
                    "    public boolean hasStop(String[] words) {\n"
                    "        for (int i = 0; i <= words.length; i++) {\n"
                    "            if (words[i] == \"STOP\") {\n"
                    "                return true;\n"
                    "            }\n"
                    "        }\n"
                    "        return false;\n"
                    "    }\n"
                    "}\n"
                ),
            }
        )
        self.assertEqual(result["primary_category"], "IMPLEMENTATION_BUG")

    def test_flask_analyze_endpoint(self):
        client = app.test_client()
        resp = client.post(
            "/analyze",
            json={
                "title": "Two Sum",
                "language": "PYTHON",
                "submitted_code": "def solve(nums):\n    pass\n",
                "verdict": "WRONG_ANSWER",
            },
        )
        self.assertEqual(resp.status_code, 200)
        body = resp.get_json()
        self.assertEqual(body["primary_category"], "INCOMPLETE_SOLUTION")


if __name__ == "__main__":
    unittest.main()
