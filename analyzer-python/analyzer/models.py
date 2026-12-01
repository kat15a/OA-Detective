from __future__ import annotations

from dataclasses import asdict, dataclass, field
from typing import Any, Literal

MistakeCategory = Literal[
    "LOGIC_ERROR",
    "EDGE_CASE",
    "TIME_COMPLEXITY",
    "IMPLEMENTATION_BUG",
    "INCOMPLETE_SOLUTION",
]

VALID_CATEGORIES: tuple[MistakeCategory, ...] = (
    "LOGIC_ERROR",
    "EDGE_CASE",
    "TIME_COMPLEXITY",
    "IMPLEMENTATION_BUG",
    "INCOMPLETE_SOLUTION",
)


@dataclass
class LineAnnotation:
    line: int
    severity: str  # "HIGH" | "MEDIUM" | "LOW"
    category: MistakeCategory
    message: str


@dataclass
class FailingTestCase:
    input: str
    expected: str
    actual_behavior: str
    reason: str


@dataclass
class StaticSignals:
    detected_complexity: str
    max_loop_depth: int
    has_recursion: bool
    has_memoization: bool
    has_empty_guard: bool
    has_boundary_guard: bool
    todo_or_stub_count: int
    syntax_valid: bool
    syntax_error: str | None = None
    findings: list[dict[str, Any]] = field(default_factory=list)


@dataclass
class DiagnosticResult:
    primary_category: MistakeCategory
    secondary_category: MistakeCategory | None
    confidence_score: float
    detected_complexity: str
    root_cause_summary: str
    line_annotations: list[LineAnnotation]
    failing_test_cases: list[FailingTestCase]
    static_signals: dict[str, Any]
    suggested_fix: str
    analysis_source: str

    def to_dict(self) -> dict[str, Any]:
        return {
            "primary_category": self.primary_category,
            "secondary_category": self.secondary_category,
            "confidence_score": round(self.confidence_score, 2),
            "detected_complexity": self.detected_complexity,
            "root_cause_summary": self.root_cause_summary,
            "line_annotations": [asdict(item) for item in self.line_annotations],
            "failing_test_cases": [asdict(item) for item in self.failing_test_cases],
            "static_signals": self.static_signals,
            "suggested_fix": self.suggested_fix,
            "analysis_source": self.analysis_source,
        }
