from __future__ import annotations

import json
import os
import urllib.error
import urllib.request
from typing import Any

from .models import (
    VALID_CATEGORIES,
    DiagnosticResult,
    FailingTestCase,
    LineAnnotation,
    MistakeCategory,
    StaticSignals,
)

CATEGORY_WEIGHTS: dict[MistakeCategory, float] = {
    "INCOMPLETE_SOLUTION": 1.15,
    "TIME_COMPLEXITY": 1.05,
    "IMPLEMENTATION_BUG": 1.0,
    "EDGE_CASE": 0.98,
    "LOGIC_ERROR": 1.0,
}


def _score_static_categories(
    signals: StaticSignals,
    verdict: str,
    passed_tests: int,
    total_tests: int,
    expected_complexity: str,
) -> tuple[MistakeCategory, MistakeCategory | None, float]:
    scores: dict[MistakeCategory, float] = {cat: 0.0 for cat in VALID_CATEGORIES}

    for f in signals.findings:
        cat = f["category"]
        sev_weight = {"HIGH": 3.0, "MEDIUM": 1.8, "LOW": 1.0}.get(f["severity"], 1.5)
        scores[cat] += sev_weight * CATEGORY_WEIGHTS[cat]

    # Contextual verdict priors
    pass_ratio = (passed_tests / total_tests) if total_tests > 0 else 0.0
    if verdict == "TIME_LIMIT_EXCEEDED":
        scores["TIME_COMPLEXITY"] += 4.5
    elif verdict == "RUNTIME_ERROR":
        scores["IMPLEMENTATION_BUG"] += 2.2
        scores["EDGE_CASE"] += 1.6
    elif verdict == "COMPILATION_ERROR":
        scores["IMPLEMENTATION_BUG"] += 3.8
    elif verdict == "WRONG_ANSWER":
        if pass_ratio >= 0.75:
            # High pass rate strongly hints edge case or subtle boundary bug
            scores["EDGE_CASE"] += 2.6
            scores["LOGIC_ERROR"] += 1.4
        elif pass_ratio <= 0.25 and signals.todo_or_stub_count > 0:
            scores["INCOMPLETE_SOLUTION"] += 4.0
        else:
            scores["LOGIC_ERROR"] += 2.2

    if signals.todo_or_stub_count > 0:
        scores["INCOMPLETE_SOLUTION"] += 3.5

    if (
        signals.detected_complexity in {"O(n^2)", "O(n^3)", "O(2^n)"}
        and expected_complexity.strip().lower() in {"o(n)", "o(n log n)", "o(log n)", "o(v + e)"}
    ):
        scores["TIME_COMPLEXITY"] += 2.5

    ranked = sorted(scores.items(), key=lambda kv: kv[1], reverse=True)
    primary = ranked[0][0] if ranked[0][1] > 0 else "LOGIC_ERROR"
    secondary = ranked[1][0] if len(ranked) > 1 and ranked[1][1] >= 1.8 else None

    total_score = sum(scores.values()) or 1.0
    confidence = min(0.97, max(0.62, 0.55 + (ranked[0][1] / total_score) * 0.42))
    return primary, secondary, confidence


def _build_default_test_cases(
    primary: MistakeCategory,
    title: str,
    topic: str,
    language: str,
    signals: StaticSignals,
) -> list[FailingTestCase]:
    if primary == "TIME_COMPLEXITY":
        return [
            FailingTestCase(
                input="n = 100,000 worst-case adversarial array",
                expected=f"Completes within time limit using optimal approach",
                actual_behavior=f"Timed out executing {signals.detected_complexity} inner traversal",
                reason="Nested iteration / repeated linear scan scales quadratically on max constraints.",
            ),
            FailingTestCase(
                input="n = 50,000 monotonically increasing elements",
                expected="Sub-second execution (< 200ms)",
                actual_behavior="Time Limit Exceeded (> 2000ms)",
                reason="Algorithm does redundant work per index instead of maintaining O(1) prefix/hash state.",
            ),
        ]
    if primary == "EDGE_CASE":
        return [
            FailingTestCase(
                input="Empty or minimal boundary input (len = 0 or len = 1)",
                expected="Returns 0 / empty result safely without out-of-bounds or inflated default",
                actual_behavior="Returns wrong initial constant (e.g. 1) or throws index error",
                reason="Missing empty/single-element boundary guard before main loop.",
            ),
            FailingTestCase(
                input="Extreme values near constraint bounds (negatives / 10^9 / duplicates)",
                expected="Exact value without overflow or duplicate miscount",
                actual_behavior="Mismatched output or integer overflow",
                reason="Assumes positive / distinct / small values outside guaranteed constraints.",
            ),
        ]
    if primary == "INCOMPLETE_SOLUTION":
        return [
            FailingTestCase(
                input="Standard non-trivial test case from OA suite",
                expected="Computed result matching problem specification",
                actual_behavior="Returns stub default value or skips core graph/DP logic",
                reason="Submission contains unfinished TODO/pass/stub sections.",
            )
        ]
    if primary == "IMPLEMENTATION_BUG":
        return [
            FailingTestCase(
                input="2-element or boundary-index input",
                expected="Terminates cleanly within valid indices",
                actual_behavior="IndexOutOfBounds / infinite loop / reference mismatch",
                reason=f"{language} implementation error in indexing, equality, or loop update.",
            )
        ]
    return [
        FailingTestCase(
            input=f"Tricky {topic} case (e.g. nested/overlapping state or duplicate target)",
            expected="Preserves full optimal invariant across all transitions",
            actual_behavior="Overwrites or skips valid candidate state",
            reason=f"Core state transition or condition in '{title}' breaks the invariant.",
        )
    ]


def _build_suggested_fix(
    primary: MistakeCategory,
    topic: str,
    expected_complexity: str,
    signals: StaticSignals,
) -> str:
    if primary == "TIME_COMPLEXITY":
        return (
            f"Replace the {signals.detected_complexity} nested loop with an {expected_complexity} algorithm "
            f"(e.g., prefix-sum hash map, two-pointer window, or Kadane-style running min/max state for {topic})."
        )
    if primary == "EDGE_CASE":
        return (
            "Add an explicit guard at the top of the function for empty/length-1 inputs, initialize accumulators "
            "neutrally (e.g. 0 or -infinity, never 1), and use 64-bit longs / safe midpoint `left + (right - left) / 2`."
        )
    if primary == "INCOMPLETE_SOLUTION":
        return (
            "Complete the core algorithm before submission: replace all TODO/pass stubs, wire the full "
            f"{topic} data structure (e.g., indegree array + Queue for topological sort), and verify all branches return."
        )
    if primary == "IMPLEMENTATION_BUG":
        return (
            "Audit loop bounds (`i < n - 1` when reading `i + 1`), binary search pointer advances (`left = mid + 1`), "
            "and language semantics (`.equals()` for Java Strings, no mutable default arguments in Python)."
        )
    return (
        f"Re-derive the invariant for {topic}: e.g., take `max(res[-1][1], end)` when merging intervals, "
        "or check `< target` instead of `<= target` for lower-bound binary search."
    )


def _summarize_root_cause(
    primary: MistakeCategory,
    title: str,
    signals: StaticSignals,
    passed_tests: int,
    total_tests: int,
) -> str:
    if signals.findings:
        top_msgs = "; ".join(f["message"] for f in signals.findings[:2])
        return f"On '{title}' ({passed_tests}/{total_tests} tests passed): {top_msgs}"
    return (
        f"On '{title}' ({passed_tests}/{total_tests} tests passed), forensic classification indicates "
        f"{primary.replace('_', ' ').title()} with detected complexity {signals.detected_complexity}."
    )


def _post_json(url: str, body: dict[str, Any], headers: dict[str, str]) -> dict[str, Any]:
    req = urllib.request.Request(
        url,
        data=json.dumps(body).encode("utf-8"),
        headers=headers,
        method="POST",
    )
    with urllib.request.urlopen(req, timeout=12.0) as resp:
        return json.loads(resp.read().decode("utf-8"))


def _call_external_llm(payload: dict[str, Any], signals: StaticSignals) -> dict[str, Any] | None:
    openai_key = os.getenv("OPENAI_API_KEY", "").strip()
    gemini_key = os.getenv("GEMINI_API_KEY", "").strip()
    base_url = os.getenv("LLM_BASE_URL", "https://api.openai.com/v1").rstrip("/")
    model = os.getenv("LLM_MODEL", "gpt-4o-mini")

    if not openai_key and not gemini_key:
        return None

    system_prompt = (
        "You are OA Detective, an expert competitive programming & online assessment forensic analyzer. "
        "Classify the student's coding mistake into one primary_category and optional secondary_category from EXACTLY: "
        "LOGIC_ERROR, EDGE_CASE, TIME_COMPLEXITY, IMPLEMENTATION_BUG, INCOMPLETE_SOLUTION. "
        "Return strict JSON with keys: primary_category, secondary_category, confidence_score, "
        "detected_complexity, root_cause_summary, line_annotations (array of {line, severity, category, message}), "
        "failing_test_cases (array of {input, expected, actual_behavior, reason}), suggested_fix."
    )
    user_prompt = json.dumps(
        {
            "title": payload.get("title"),
            "topic": payload.get("topic"),
            "language": payload.get("language"),
            "problem_statement": payload.get("problem_statement"),
            "constraints_text": payload.get("constraints_text"),
            "expected_complexity": payload.get("expected_complexity"),
            "verdict": payload.get("verdict"),
            "passed_tests": payload.get("passed_tests"),
            "total_tests": payload.get("total_tests"),
            "submitted_code": payload.get("submitted_code"),
            "static_signals": {
                "detected_complexity": signals.detected_complexity,
                "max_loop_depth": signals.max_loop_depth,
                "findings": signals.findings,
            },
        },
        indent=2,
    )

    try:
        if openai_key:
            data = _post_json(
                f"{base_url}/chat/completions",
                {
                    "model": model,
                    "response_format": {"type": "json_object"},
                    "messages": [
                        {"role": "system", "content": system_prompt},
                        {"role": "user", "content": user_prompt},
                    ],
                    "temperature": 0.1,
                },
                {"Authorization": f"Bearer {openai_key}", "Content-Type": "application/json"},
            )
            content = data["choices"][0]["message"]["content"]
            return json.loads(content)

        if gemini_key:
            gemini_model = os.getenv("GEMINI_MODEL", "gemini-2.0-flash")
            data = _post_json(
                f"https://generativelanguage.googleapis.com/v1beta/models/{gemini_model}:generateContent?key={gemini_key}",
                {
                    "contents": [{"parts": [{"text": f"{system_prompt}\n\n{user_prompt}"}]}],
                    "generationConfig": {"responseMimeType": "application/json", "temperature": 0.1},
                },
                {"Content-Type": "application/json"},
            )
            text = data["candidates"][0]["content"]["parts"][0]["text"]
            return json.loads(text)
    except (urllib.error.URLError, KeyError, ValueError, TimeoutError):
        return None
    return None


def diagnose_submission(payload: dict[str, Any], signals: StaticSignals) -> DiagnosticResult:
    verdict = str(payload.get("verdict") or "WRONG_ANSWER").upper()
    passed_tests = int(payload.get("passed_tests") or 0)
    total_tests = int(payload.get("total_tests") or 15)
    expected_complexity = str(payload.get("expected_complexity") or "O(n)")
    title = str(payload.get("title") or "Untitled OA Problem")
    topic = str(payload.get("topic") or "Algorithms")
    language = str(payload.get("language") or "PYTHON").upper()

    llm_data = _call_external_llm(payload, signals)
    if llm_data and llm_data.get("primary_category") in VALID_CATEGORIES:
        primary: MistakeCategory = llm_data["primary_category"]
        sec_raw = llm_data.get("secondary_category")
        secondary: MistakeCategory | None = sec_raw if sec_raw in VALID_CATEGORIES and sec_raw != primary else None
        annotations = [
            LineAnnotation(
                line=int(a.get("line", 1)),
                severity=str(a.get("severity", "MEDIUM")).upper(),
                category=a["category"] if a.get("category") in VALID_CATEGORIES else primary,
                message=str(a.get("message", "")),
            )
            for a in llm_data.get("line_annotations", [])
            if a.get("message")
        ]
        failing_cases = [
            FailingTestCase(
                input=str(tc.get("input", "")),
                expected=str(tc.get("expected", "")),
                actual_behavior=str(tc.get("actual_behavior", "")),
                reason=str(tc.get("reason", "")),
            )
            for tc in llm_data.get("failing_test_cases", [])
        ] or _build_default_test_cases(primary, title, topic, language, signals)

        return DiagnosticResult(
            primary_category=primary,
            secondary_category=secondary,
            confidence_score=float(llm_data.get("confidence_score", 0.9)),
            detected_complexity=str(llm_data.get("detected_complexity") or signals.detected_complexity),
            root_cause_summary=str(llm_data.get("root_cause_summary") or _summarize_root_cause(primary, title, signals, passed_tests, total_tests)),
            line_annotations=annotations,
            failing_test_cases=failing_cases,
            static_signals={
                "detected_complexity": signals.detected_complexity,
                "max_loop_depth": signals.max_loop_depth,
                "has_recursion": signals.has_recursion,
                "has_memoization": signals.has_memoization,
                "has_empty_guard": signals.has_empty_guard,
                "todo_or_stub_count": signals.todo_or_stub_count,
                "syntax_valid": signals.syntax_valid,
                "findings": signals.findings,
            },
            suggested_fix=str(llm_data.get("suggested_fix") or _build_suggested_fix(primary, topic, expected_complexity, signals)),
            analysis_source="LLM_HYBRID",
        )

    # Deterministic AST + Heuristic Forensic Engine
    primary, secondary, confidence = _score_static_categories(
        signals=signals,
        verdict=verdict,
        passed_tests=passed_tests,
        total_tests=total_tests,
        expected_complexity=expected_complexity,
    )

    annotations = [
        LineAnnotation(
            line=int(f["line"]),
            severity=str(f["severity"]),
            category=f["category"],
            message=str(f["message"]),
        )
        for f in signals.findings
    ]
    if not annotations:
        annotations = [
            LineAnnotation(
                line=1,
                severity="MEDIUM",
                category=primary,
                message=f"Review {topic} state invariants and boundary conditions for '{title}'.",
            )
        ]

    failing_cases = _build_default_test_cases(primary, title, topic, language, signals)
    summary = _summarize_root_cause(primary, title, signals, passed_tests, total_tests)
    suggested_fix = _build_suggested_fix(primary, topic, expected_complexity, signals)

    return DiagnosticResult(
        primary_category=primary,
        secondary_category=secondary,
        confidence_score=confidence,
        detected_complexity=signals.detected_complexity,
        root_cause_summary=summary,
        line_annotations=annotations,
        failing_test_cases=failing_cases,
        static_signals={
            "detected_complexity": signals.detected_complexity,
            "max_loop_depth": signals.max_loop_depth,
            "has_recursion": signals.has_recursion,
            "has_memoization": signals.has_memoization,
            "has_empty_guard": signals.has_empty_guard,
            "todo_or_stub_count": signals.todo_or_stub_count,
            "syntax_valid": signals.syntax_valid,
            "findings": signals.findings,
        },
        suggested_fix=suggested_fix,
        analysis_source="AST_STATIC_ENGINE",
    )
