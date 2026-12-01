from __future__ import annotations

import re
from typing import Any

from .models import MistakeCategory, StaticSignals

JAVA_TODO_RE = re.compile(r"//\s*(TODO|FIXME|XXX|HACK)\b", re.IGNORECASE)
LOOP_HEADER_RE = re.compile(r"^\s*(?:for|while)\s*\(")
CLASS_METHOD_RE = re.compile(
    r"(?:public|private|protected)\s+(?:static\s+)?[\w<>\[\],\s]+\s+(\w+)\s*\([^)]*\)\s*\{"
)
CONSTRAINT_N_RE = re.compile(r"10\^([4-9])|([1-9]\d{4,})")


def _max_input_scale(constraints_text: str) -> int:
    max_exp = 3
    for m in CONSTRAINT_N_RE.finditer(constraints_text or ""):
        if m.group(1):
            max_exp = max(max_exp, int(m.group(1)))
        elif m.group(2):
            max_exp = max(max_exp, len(m.group(2)) - 1)
    return 10**max_exp


def _add_finding(
    findings: list[dict[str, Any]],
    category: MistakeCategory,
    line: int,
    severity: str,
    code: str,
    message: str,
) -> None:
    findings.append(
        {
            "category": category,
            "line": max(1, line),
            "severity": severity,
            "code": code,
            "message": message,
        }
    )


def analyze_java_code(
    code: str,
    constraints_text: str = "",
    expected_complexity: str = "O(n)",
    verdict: str = "WRONG_ANSWER",
) -> StaticSignals:
    lines = code.splitlines() or [""]
    findings: list[dict[str, Any]] = []

    brace_depth = 0
    loop_depths: list[int] = []
    max_loop_depth = 0
    todo_count = 0
    has_empty_guard = False
    has_boundary_guard = False
    has_memoization = False
    has_recursion = False
    method_names: set[str] = set()

    # Collect method names first
    for ln in lines:
        m = CLASS_METHOD_RE.search(ln)
        if m:
            method_names.add(m.group(1))

    # Track loop nesting via brace depth stack
    for idx, raw_line in enumerate(lines, start=1):
        line = raw_line.strip()

        if JAVA_TODO_RE.search(raw_line):
            todo_count += 1
            _add_finding(
                findings,
                "INCOMPLETE_SOLUTION",
                idx,
                "HIGH",
                "TODO_COMMENT",
                "Java code contains a TODO/FIXME comment leaving core logic unimplemented.",
            )

        if "UnsupportedOperationException" in raw_line:
            todo_count += 1
            _add_finding(
                findings,
                "INCOMPLETE_SOLUTION",
                idx,
                "HIGH",
                "UNSUPPORTED_OP_STUB",
                "Throws UnsupportedOperationException stub instead of solving the problem.",
            )

        # Guards
        if re.search(r"(\.length\s*==\s*0|\.isEmpty\(\)|==\s*null|\.length\s*<\s*2|\.length\s*<=\s*1)", raw_line):
            has_empty_guard = True
            has_boundary_guard = True

        # Memoization markers
        if re.search(r"\b(memo|dp|cache)\b", raw_line):
            has_memoization = True

        # Check recursion (method called inside another line after signature)
        for mname in method_names:
            if re.search(rf"\b{re.escape(mname)}\s*\(", raw_line) and not CLASS_METHOD_RE.search(raw_line):
                has_recursion = True

        # Binary search bugs: (left + right) / 2 overflow or <= vs < mismatch
        if re.search(r"\(\s*(?:left|low|l)\s*\+\s*(?:right|high|r)\s*\)\s*/\s*2", raw_line):
            _add_finding(
                findings,
                "EDGE_CASE",
                idx,
                "MEDIUM",
                "MIDPOINT_INT_OVERFLOW",
                "'(left + right) / 2' can overflow 32-bit int for large indices; use 'left + (right - left) / 2'.",
            )

        if re.search(r"if\s*\(\s*nums\[mid\]\s*<=\s*target\s*\)", raw_line) and "left = mid + 1" in "\n".join(lines[idx - 1 : idx + 3]):
            _add_finding(
                findings,
                "LOGIC_ERROR",
                idx,
                "HIGH",
                "LOWER_BOUND_COMPARATOR_ERROR",
                "Using 'nums[mid] <= target' with 'left = mid + 1' skips equal target occurrences and breaks lower-bound search.",
            )

        # String == comparison bug
        if re.search(r"\b\w+\s*==\s*\"|\"\s*==\s*\w+", raw_line):
            _add_finding(
                findings,
                "IMPLEMENTATION_BUG",
                idx,
                "HIGH",
                "STRING_REFERENCE_EQUALITY",
                "Compares Java Strings with '==' instead of '.equals()', comparing object references instead of values.",
            )

        # Off-by-one <= length
        if re.search(r"<\=\s*\w+\.(?:length|size\(\))", raw_line):
            _add_finding(
                findings,
                "IMPLEMENTATION_BUG",
                idx,
                "HIGH",
                "OFF_BY_ONE_LENGTH",
                "Loop condition '<= length/size()' accesses one index past the end and throws IndexOutOfBoundsException.",
            )

        # Integer overflow risk when constraints mention 10^9 and int accumulators used
        if re.search(r"\bint\s+(?:sum|prod|ans|res|total)\b", raw_line) and ("10^9" in constraints_text or "10^7" in constraints_text):
            _add_finding(
                findings,
                "EDGE_CASE",
                idx,
                "MEDIUM",
                "INT_OVERFLOW_ACCUMULATOR",
                "Uses 32-bit 'int' accumulator under large value constraints; use 'long' to prevent silent overflow.",
            )

        # Pop loops when brace closes
        open_braces = raw_line.count("{")
        close_braces = raw_line.count("}")

        if LOOP_HEADER_RE.search(line):
            loop_depths.append(brace_depth + 1)
            cur_depth = len(loop_depths)
            max_loop_depth = max(max_loop_depth, cur_depth)
            if cur_depth >= 2:
                _add_finding(
                    findings,
                    "TIME_COMPLEXITY",
                    idx,
                    "HIGH",
                    "NESTED_LOOP",
                    f"Nested Java loop depth {cur_depth} yields O(n^{cur_depth}) time complexity.",
                )

        if len(loop_depths) >= 1:
            if "Arrays.sort" in raw_line or "Collections.sort" in raw_line:
                _add_finding(
                    findings,
                    "TIME_COMPLEXITY",
                    idx,
                    "HIGH",
                    "SORT_INSIDE_LOOP",
                    "Sorting inside a loop multiplies time complexity by O(n log n).",
                )
            if re.search(r"\bString\s+\w+\s*=|\w+\s*\+=\s*", raw_line) and ("String" in code and "+=" in raw_line):
                _add_finding(
                    findings,
                    "TIME_COMPLEXITY",
                    idx,
                    "MEDIUM",
                    "STRING_CONCAT_IN_LOOP",
                    "Concatenating String inside a loop creates O(n^2) copies; use StringBuilder.",
                )

        brace_depth += open_braces - close_braces
        while loop_depths and brace_depth < loop_depths[-1]:
            loop_depths.pop()

    # Check unbalanced braces
    syntax_valid = brace_depth == 0
    syntax_error = None if syntax_valid else "Unbalanced curly braces '{' / '}' in Java submission."
    if not syntax_valid:
        _add_finding(
            findings,
            "IMPLEMENTATION_BUG",
            len(lines),
            "HIGH",
            "SYNTAX_BRACE_MISMATCH",
            syntax_error,
        )

    # Check hardcoded trivial return in incomplete methods (e.g., return true; // stub)
    if todo_count > 0 and re.search(r"\breturn\s+(?:true|false|0|-1|null)\s*;", code):
        _add_finding(
            findings,
            "INCOMPLETE_SOLUTION",
            len(lines),
            "HIGH",
            "STUB_DEFAULT_RETURN",
            "Method returns a placeholder default value alongside TODO markers without completing the algorithm.",
        )

    # Check index [0] without empty guard
    if re.search(r"\b\w+\[0\]", code) and not has_empty_guard:
        line_no = next((i for i, l in enumerate(lines, 1) if "[0]" in l), 1)
        _add_finding(
            findings,
            "EDGE_CASE",
            line_no,
            "MEDIUM",
            "UNCHECKED_FIRST_ELEMENT",
            "Indexes '[0]' without verifying array length > 0 first.",
        )

    has_sort = "Arrays.sort" in code or "Collections.sort" in code or ".sort(" in code
    if max_loop_depth >= 3:
        detected = f"O(n^{max_loop_depth})"
    elif max_loop_depth == 2:
        detected = "O(n^2)"
    elif has_recursion and not has_memoization:
        detected = "O(2^n)"
    elif has_sort:
        detected = "O(n log n)"
    elif max_loop_depth == 1:
        detected = "O(n)"
    else:
        detected = "O(1)"

    max_n = _max_input_scale(constraints_text)
    if (
        detected in {"O(n^2)", "O(n^3)", "O(2^n)"}
        and max_n >= 10_000
        and not any(f["code"] == "NESTED_LOOP" for f in findings)
    ):
        _add_finding(
            findings,
            "TIME_COMPLEXITY",
            1,
            "HIGH",
            "COMPLEXITY_EXCEEDS_CONSTRAINTS",
            f"Detected {detected} complexity will TLE for n up to {max_n:,}.",
        )

    if verdict == "TIME_LIMIT_EXCEEDED" and not any(f["category"] == "TIME_COMPLEXITY" for f in findings):
        _add_finding(
            findings,
            "TIME_COMPLEXITY",
            1,
            "HIGH",
            "TLE_VERDICT_SIGNAL",
            f"Verdict is TIME_LIMIT_EXCEEDED with detected complexity {detected}.",
        )

    return StaticSignals(
        detected_complexity=detected,
        max_loop_depth=max_loop_depth,
        has_recursion=has_recursion,
        has_memoization=has_memoization,
        has_empty_guard=has_empty_guard,
        has_boundary_guard=has_boundary_guard,
        todo_or_stub_count=todo_count,
        syntax_valid=syntax_valid,
        syntax_error=syntax_error,
        findings=findings,
    )
