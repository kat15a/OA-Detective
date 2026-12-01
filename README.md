# OA Detective — Online Assessment Weakness Analyzer

An AI-powered coding assessment forensics platform that analyzes a student's OA submission history, classifies exact failure root causes into **5 actionable categories**, and generates a **targeted practice plan** prioritized by recurring mistakes.

## Key Capabilities

1. **5-Category Mistake Classification**
   - **Logic Errors (`LOGIC_ERROR`)** — Broken invariants, incorrect greedy/DP transitions, comparator boundary errors.
   - **Edge Cases (`EDGE_CASE`)** — Missing empty/single-element guards, non-zero accumulator initialization, `int` overflow, duplicate handling.
   - **Time Complexity (`TIME_COMPLEXITY`)** — Nested loops vs constraints, unmemoized recursion, O(n) list operations inside loops.
   - **Implementation Bugs (`IMPLEMENTATION_BUG`)** — Off-by-one bounds, Java `String ==` reference equality, binary search infinite loops, syntax errors.
   - **Incomplete Solutions (`INCOMPLETE_SOLUTION`)** — `TODO`/`FIXME` comments, `pass`/`...` stubs, placeholder return values.

2. **Hybrid Static AST + LLM Code Analysis (`analyzer-python/`)**
   - Python `ast` visitor for loop nesting depth, amortized two-pointer sliding window detection, recursion/memoization checks, and boundary guards.
   - Java structural & complexity analyzer for loop depth, midpoint/accumulator overflow, `.equals()` vs `==`, and array bounds.
   - Optional OpenAI / Gemini LLM diagnostic enrichment with deterministic AST/rule-engine fallback.

3. **Targeted Practice Plan Engine (`backend-java/`)**
   - Java 21 Spring Boot REST API + JPA persistence targeting **MySQL 8.0** (with an `h2` MySQL-mode profile for zero-config local evaluation).
   - Aggregates recurring mistake counts, severity, and DSA topics to generate ranked practice drills, pre-submission checklists, and curated problem sets.

4. **Forensic Dashboard (`frontend/`)**
   - React + Vite UI with Overview analytics, Topic × Weakness heatmap, Assessment Pass-Rate Timeline, Interactive Code Forensics Lab, Filterable Case Files, and Practice Plan tracker.

## Project Structure

- `database/schema.sql` & `database/seed.sql` — MySQL 8.0 schema and sample OA submissions
- `analyzer-python/` — Flask + Python AST / Java analyzer + LLM diagnostic service (port `5001`)
- `backend-java/` — Java 21 Spring Boot Core API & Targeted Practice Plan Engine (port `8080`)
- `frontend/` — React + Vite forensic dashboard (port `5173`)
- `start-all.ps1` — PowerShell launcher for all 3 services

## How to Run Locally

### 1. Database (MySQL 8.0 or H2 Fallback)
- **Option A (MySQL 8.0):** Start MySQL on port `3306`, run `database/schema.sql`, and set `DB_USER` / `DB_PASSWORD` if needed.
- **Option B (Zero-config H2 MySQL-mode):** Pass `-Dspring-boot.run.profiles=h2` when launching the Java backend (or `.\start-all.ps1 -UseH2`).

### 2. Python Code Analyzer & LLM Service (Port 5001)
```powershell
cd analyzer-python
python app.py
```
*(Optional)* Set `OPENAI_API_KEY` or `GEMINI_API_KEY` to enable LLM-hybrid diagnostics; otherwise the AST + heuristic engine runs automatically.

### 3. Java Spring Boot Backend (Port 8080)
```powershell
cd backend-java
# With MySQL:
mvn spring-boot:run
# Or with H2 MySQL-mode:
mvn spring-boot:run -Dspring-boot.run.profiles=h2
```

### 4. React Frontend (Port 5173)
```powershell
cd frontend
npm install
npm run dev
```

### Quick Launch (All Services)
```powershell
.\start-all.ps1 -UseH2
```

