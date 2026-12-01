from __future__ import annotations

import ast
import re
from typing import Any

from .models import MistakeCategory, StaticSignals

TODO_RE = re.compile(r"#\s*(TODO|FIXME|XXX|HACK)\b", re.IGNORECASE)
CONSTRAINT_N_RE = re.compile(r"10\^([4-9])|([1-9]\d{4,})")


def _max_input_scale(constraints_text: str) -> int:
    """Estimate maximum input size N from constraint text."""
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


class _PythonAstVisitor(ast.NodeVisitor):
    def __init__(self, source_lines: list[str]) -> None:
        self.source_lines = source_lines
        self.loop_depth = 0
        self.max_loop_depth = 0
        self.function_names: set[str] = set()
        self.current_function: str | None = None
        self.has_recursion = False
        self.has_memoization = False
        self.has_empty_guard = False
        self.has_boundary_guard = False
        self.todo_or_stub_count = 0
        self.findings: list[dict[str, Any]] = []
        self.loop_targets: list[tuple[str, int]] = []
        self.initialized_best_constants: list[tuple[int, int | float]] = []

    def visit_FunctionDef(self, node: ast.FunctionDef) -> Any:
        self.function_names.add(node.name)
        prev_fn = self.current_function
        self.current_function = node.name

        for dec in node.decorator_list:
            dec_src = ast.unparse(dec) if hasattr(ast, "unparse") else ""
            if "cache" in dec_src or "lru_cache" in dec_src:
                self.has_memoization = True

        # Mutable default args check
        for default in node.args.defaults:
            if isinstance(default, (ast.List, ast.Dict, ast.Set)):
                _add_finding(
                    self.findings,
                    "IMPLEMENTATION_BUG",
                    node.lineno,
                    "HIGH",
                    "MUTABLE_DEFAULT_ARG",
                    f"Function '{node.name}' uses a mutable default argument, causing state leakage across test cases.",
                )

        # Stub / incomplete body check
        real_stmts = [
            stmt
            for stmt in node.body
            if not (
                isinstance(stmt, ast.Expr)
                and isinstance(stmt.value, ast.Constant)
                and isinstance(stmt.value.value, str)
            )
        ]
        if not real_stmts or all(
            isinstance(s, ast.Pass)
            or (
                isinstance(s, ast.Expr)
                and isinstance(s.value, ast.Constant)
                and s.value.value is Ellipsis
            )
            for s in real_stmts
        ):
            self.todo_or_stub_count += 1
            _add_finding(
                self.findings,
                "INCOMPLETE_SOLUTION",
                node.lineno,
                "HIGH",
                "STUB_FUNCTION",
                f"Function '{node.name}' contains only a stub/pass body and is not implemented.",
            )

        # Constant-only return without using parameters
        if (
            len(real_stmts) == 1
            and isinstance(real_stmts[0], ast.Return)
            and isinstance(real_stmts[0].value, ast.Constant)
            and len(node.args.args) > 0
        ):
            self.todo_or_stub_count += 1
            _add_finding(
                self.findings,
                "INCOMPLETE_SOLUTION",
                real_stmts[0].lineno,
                "HIGH",
                "HARDCODED_RETURN",
                f"Function '{node.name}' returns a hardcoded constant without processing inputs.",
            )

        self.generic_visit(node)
        self.current_function = prev_fn

    def visit_Pass(self, node: ast.Pass) -> Any:
        self.todo_or_stub_count += 1
        _add_finding(
            self.findings,
            "INCOMPLETE_SOLUTION",
            node.lineno,
            "HIGH",
            "PASS_STATEMENT",
            "Found 'pass' placeholder indicating an unfinished branch or handler.",
        )

    def visit_Raise(self, node: ast.Raise) -> Any:
        if node.exc and "NotImplementedError" in ast.dump(node.exc):
            self.todo_or_stub_count += 1
            _add_finding(
                self.findings,
                "INCOMPLETE_SOLUTION",
                node.lineno,
                "HIGH",
                "NOT_IMPLEMENTED_ERROR",
                "Raises NotImplementedError instead of returning a computed answer.",
            )
        self.generic_visit(node)

    def visit_Assign(self, node: ast.Assign) -> Any:
        # Detect suspicious best = 1 or best = 0 initialization before empty/negative cases
        if isinstance(node.value, ast.Constant) and isinstance(node.value.value, (int, float)):
            for target in node.targets:
                if isinstance(target, ast.Name) and target.id in {"best", "ans", "res", "max_len", "max_val"}:
                    if node.value.value > 0:
                        self.initialized_best_constants.append((node.lineno, node.value.value))
                        _add_finding(
                            self.findings,
                            "EDGE_CASE",
                            node.lineno,
                            "HIGH",
                            "NON_ZERO_INITIAL_ACCUMULATOR",
                            f"'{target.id}' is initialized to {node.value.value}, which fails on empty or degenerate inputs (expected 0 or -inf).",
                        )

        # Detect overwriting res[-1][1] = end instead of max(res[-1][1], end) in interval merge patterns
        if len(node.targets) == 1 and isinstance(node.targets[0], ast.Subscript):
            target_src = ast.unparse(node.targets[0]) if hasattr(ast, "unparse") else ""
            val_src = ast.unparse(node.value) if hasattr(ast, "unparse") else ""
            if "[-1][1]" in target_src and "max(" not in val_src and val_src in {"end", "interval[1]", "e"}:
                _add_finding(
                    self.findings,
                    "LOGIC_ERROR",
                    node.lineno,
                    "HIGH",
                    "INTERVAL_OVERWRITE_NO_MAX",
                    f"Assigning '{target_src} = {val_src}' without max() shrinks an already-wider merged interval when nested intervals occur.",
                )

        # Detect memo dictionary initialization
        if isinstance(node.value, ast.Dict):
            for target in node.targets:
                if isinstance(target, ast.Name) and any(
                    k in target.id.lower() for k in ("memo", "dp", "cache", "seen")
                ):
                    self.has_memoization = True
        self.generic_visit(node)

    def visit_If(self, node: ast.If) -> Any:
        test_src = ast.unparse(node.test) if hasattr(ast, "unparse") else ""
        lowered = test_src.lower()
        if any(tok in lowered for tok in ("not ", "== 0", "is none", "len(", "<= 1", "< 2")):
            self.has_empty_guard = True
            self.has_boundary_guard = True

        # Detect missing max in interval or dp update? Covered in Assign
        self.generic_visit(node)

    def _is_monotonic_two_pointer_while(self, node: ast.While) -> bool:
        """Detect amortized O(n) sliding-window shrinking loops inside an outer loop."""
        body_src = ast.unparse(node) if hasattr(ast, "unparse") else ""
        pointer_hints = ("left += 1", "l += 1", "low += 1", "start += 1", "i += 1")
        return self.loop_depth >= 1 and any(h in body_src for h in pointer_hints)

    def _enter_loop(self, node: ast.AST, iterable_src: str = "", amortized_two_pointer: bool = False) -> None:
        if amortized_two_pointer:
            self.generic_visit(node)
            return

        self.loop_depth += 1
        self.max_loop_depth = max(self.max_loop_depth, self.loop_depth)
        if self.loop_depth >= 2:
            _add_finding(
                self.findings,
                "TIME_COMPLEXITY",
                getattr(node, "lineno", 1),
                "HIGH",
                "NESTED_LOOP",
                f"Nested loop depth {self.loop_depth} detected (O(n^{self.loop_depth}) time), likely exceeding OA time limits for large n.",
            )

        self.generic_visit(node)
        self.loop_depth -= 1

    def visit_For(self, node: ast.For) -> Any:
        iter_src = ast.unparse(node.iter) if hasattr(ast, "unparse") else ""
        if isinstance(node.target, ast.Name):
            self.loop_targets.append((node.target.id, node.lineno))
        self._enter_loop(node, iter_src)

    def visit_While(self, node: ast.While) -> Any:
        test_src = ast.unparse(node.test) if hasattr(ast, "unparse") else ""
        if "<" in test_src and "=" not in test_src and "left" in test_src and "right" in test_src:
            # Check body for left = mid + 1 and right = mid style binary search patterns
            body_src = ast.unparse(node) if hasattr(ast, "unparse") else ""
            if "mid" in body_src and "left = mid" in body_src and "right = mid" in body_src and "mid + 1" not in body_src:
                _add_finding(
                    self.findings,
                    "IMPLEMENTATION_BUG",
                    node.lineno,
                    "HIGH",
                    "BINARY_SEARCH_INFINITE_LOOP",
                    "Binary search uses 'left = mid' with 'while left < right' and floor mid, risking an infinite loop on 2-element ranges.",
                )
        amortized = self._is_monotonic_two_pointer_while(node)
        self._enter_loop(node, amortized_two_pointer=amortized)

    def visit_Call(self, node: ast.Call) -> Any:
        fn_name = ""
        if isinstance(node.func, ast.Name):
            fn_name = node.func.id
        elif isinstance(node.func, ast.Attribute):
            fn_name = node.func.attr

        if self.current_function and fn_name == self.current_function:
            self.has_recursion = True

        if self.loop_depth >= 1:
            if fn_name in {"sort", "sorted"}:
                _add_finding(
                    self.findings,
                    "TIME_COMPLEXITY",
                    node.lineno,
                    "HIGH",
                    "SORT_INSIDE_LOOP",
                    f"Calling '{fn_name}()' inside a loop adds O(n log n) per iteration.",
                )
            elif fn_name in {"remove", "index", "count"}:
                _add_finding(
                    self.findings,
                    "TIME_COMPLEXITY",
                    node.lineno,
                    "MEDIUM",
                    "LINEAR_OP_IN_LOOP",
                    f"List method '.{fn_name}()' inside a loop performs an O(n) scan per iteration.",
                )
            elif fn_name == "pop" and node.args and isinstance(node.args[0], ast.Constant) and node.args[0].value == 0:
                _add_finding(
                    self.findings,
                    "TIME_COMPLEXITY",
                    node.lineno,
                    "MEDIUM",
                    "POP_ZERO_IN_LOOP",
                    "Calling '.pop(0)' on a Python list shifts all elements in O(n); use collections.deque.popleft().",
                )

        self.generic_visit(node)

    def visit_Compare(self, node: ast.Compare) -> Any:
        if self.loop_depth >= 1:
            for op in node.ops:
                if isinstance(op, (ast.In, ast.NotIn)):
                    # Heuristic: membership check against variable named arr/nums/list/res
                    comp_src = ast.unparse(node.comparators[0]) if node.comparators and hasattr(ast, "unparse") else ""
                    if any(hint in comp_src.lower() for hint in ("arr", "nums", "list", "items", "res", "ans")):
                        _add_finding(
                            self.findings,
                            "TIME_COMPLEXITY",
                            node.lineno,
                            "MEDIUM",
                            "LINEAR_IN_CHECK",
                            f"Membership check against list-like '{comp_src}' inside loop is O(n); convert to a set for O(1) lookup.",
                        )
        self.generic_visit(node)

    def visit_Subscript(self, node: ast.Subscript) -> Any:
        # Check arr[i + 1] without length-1 bound guard
        slice_src = ast.unparse(node.slice) if hasattr(ast, "unparse") else ""
        if "+ 1" in slice_src:
            full_code = "\n".join(self.source_lines)
            if "len(" in full_code and "- 1" not in full_code:
                _add_finding(
                    self.findings,
                    "IMPLEMENTATION_BUG",
                    node.lineno,
                    "MEDIUM",
                    "OFF_BY_ONE_INDEX",
                    f"Indexing with '{slice_src}' without '- 1' loop bound can raise IndexError on the last element.",
                )
        self.generic_visit(node)


def analyze_python_code(
    code: str,
    constraints_text: str = "",
    expected_complexity: str = "O(n)",
    verdict: str = "WRONG_ANSWER",
) -> StaticSignals:
    lines = code.splitlines() or [""]
    findings: list[dict[str, Any]] = []
    todo_count = 0

    for idx, line in enumerate(lines, start=1):
        if TODO_RE.search(line):
            todo_count += 1
            _add_finding(
                findings,
                "INCOMPLETE_SOLUTION",
                idx,
                "HIGH",
                "TODO_COMMENT",
                "Code contains a TODO/FIXME marker indicating unfinished implementation.",
            )
        if re.search(r"^\s*\.\.\.\s*$", line):
            todo_count += 1
            _add_finding(
                findings,
                "INCOMPLETE_SOLUTION",
                idx,
                "HIGH",
                "ELLIPSIS_STUB",
                "Ellipsis '...' placeholder leaves implementation incomplete.",
            )

    try:
        tree = ast.parse(code)
    except SyntaxError as exc:
        err_line = exc.lineno or 1
        _add_finding(
            findings,
            "IMPLEMENTATION_BUG",
            err_line,
            "HIGH",
            "SYNTAX_ERROR",
            f"Python syntax error at line {err_line}: {exc.msg}",
        )
        return StaticSignals(
            detected_complexity="UNKNOWN",
            max_loop_depth=0,
            has_recursion=False,
            has_memoization=False,
            has_empty_guard=False,
            has_boundary_guard=False,
            todo_or_stub_count=todo_count,
            syntax_valid=False,
            syntax_error=f"Line {err_line}: {exc.msg}",
            findings=findings,
        )

    visitor = _PythonAstVisitor(lines)
    visitor.visit(tree)
    findings.extend(visitor.findings)

    # Recursion without memoization check
    if visitor.has_recursion and not visitor.has_memoization:
        _add_finding(
            findings,
            "TIME_COMPLEXITY",
            1,
            "HIGH",
            "UNMEMOIZED_RECURSION",
            "Recursive calls detected without @lru_cache/@cache or memo dictionary, risking exponential blowup.",
        )

    # Check empty guard missing when indexing nums[0] / arr[0] / s[0]
    if re.search(r"\b\w+\[0\]", code) and not visitor.has_empty_guard:
        match_line = 1
        for i, ln in enumerate(lines, start=1):
            if "[0]" in ln:
                match_line = i
                break
        _add_finding(
            findings,
            "EDGE_CASE",
            match_line,
            "HIGH",
            "UNCHECKED_FIRST_ELEMENT",
            "Accesses index [0] without checking whether the input sequence is empty.",
        )

    # Check single-loop + sorting vs O(n) expectation
    has_sort = ".sort(" in code or "sorted(" in code
    if visitor.max_loop_depth >= 3:
        detected = f"O(n^{visitor.max_loop_depth})"
    elif visitor.max_loop_depth == 2:
        detected = "O(n^2)"
    elif visitor.has_recursion and not visitor.has_memoization:
        detected = "O(2^n)"
    elif has_sort:
        detected = "O(n log n)"
    elif visitor.max_loop_depth == 1:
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
            f"Detected {detected} complexity cannot finish within time limit for n <= {max_n:,}.",
        )
    elif detected == "O(n log n)" and expected_complexity.strip().lower() in {"o(n)", "o(log n)"}:
        _add_finding(
            findings,
            "TIME_COMPLEXITY",
            1,
            "MEDIUM",
            "SUBOPTIMAL_SORTING",
            f"Detected {detected} (via sorting) while optimal constraint target is {expected_complexity}.",
        )

    # If verdict is TLE and we didn't flag complexity yet
    if verdict == "TIME_LIMIT_EXCEEDED" and not any(f["category"] == "TIME_COMPLEXITY" for f in findings):
        _add_finding(
            findings,
            "TIME_COMPLEXITY",
            1,
            "HIGH",
            "TLE_VERDICT_SIGNAL",
            f"Submission hit Time Limit Exceeded with {detected} structure; optimize inner transitions or data structures.",
        )

    return StaticSignals(
        detected_complexity=detected,
        max_loop_depth=visitor.max_loop_depth,
        has_recursion=visitor.has_recursion,
        has_memoization=visitor.has_memoization,
        has_empty_guard=visitor.has_empty_guard,
        has_boundary_guard=visitor.has_boundary_guard,
        todo_or_stub_count=visitor.todo_or_stub_count + todo_count,
        syntax_valid=True,
        syntax_error=None,
        findings=findings,
    )
