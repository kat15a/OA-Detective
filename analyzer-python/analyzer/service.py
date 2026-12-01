from __future__ import annotations

from typing import Any

from .java_code_analyzer import analyze_java_code
from .llm_diagnostician import diagnose_submission
from .python_ast_analyzer import analyze_python_code


def analyze_submission(payload: dict[str, Any]) -> dict[str, Any]:
    language = str(payload.get("language") or "PYTHON").strip().upper()
    code = str(payload.get("submitted_code") or "")
    constraints_text = str(payload.get("constraints_text") or "")
    expected_complexity = str(payload.get("expected_complexity") or "O(n)")
    verdict = str(payload.get("verdict") or "WRONG_ANSWER").upper()

    if language == "JAVA":
        signals = analyze_java_code(
            code=code,
            constraints_text=constraints_text,
            expected_complexity=expected_complexity,
            verdict=verdict,
        )
    else:
        signals = analyze_python_code(
            code=code,
            constraints_text=constraints_text,
            expected_complexity=expected_complexity,
            verdict=verdict,
        )

    result = diagnose_submission(payload, signals)
    return result.to_dict()
