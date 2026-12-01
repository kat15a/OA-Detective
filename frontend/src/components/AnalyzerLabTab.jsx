import React, { useState } from "react";
import { Microscope, Play, Sparkles } from "lucide-react";
import { api } from "../api";
import { SUBMISSION_PRESETS } from "../constants";
import ForensicReport from "./ForensicReport";

export default function AnalyzerLabTab({ onAnalyzed }) {
  const [form, setForm] = useState({
    studentId: 1,
    ...SUBMISSION_PRESETS[0].data,
  });
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState("");
  const [latestResult, setLatestResult] = useState(null);

  const updateField = (key, value) => {
    setForm((prev) => ({ ...prev, [key]: value }));
  };

  const loadPreset = (preset) => {
    setForm({ studentId: 1, ...preset.data });
    setError("");
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setSubmitting(true);
    setError("");
    try {
      const payload = {
        ...form,
        passedTests: Number(form.passedTests),
        totalTests: Number(form.totalTests),
        runtimeMs: form.runtimeMs ? Number(form.runtimeMs) : null,
      };
      const result = await api.analyzeSubmission(payload);
      setLatestResult(result);
      if (onAnalyzed) onAnalyzed(result);
    } catch (err) {
      setError(err.message || "Failed to analyze submission.");
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div>
      <div className="card" style={{ marginBottom: 18 }}>
        <div className="card-header">
          <h2 className="card-title">
            <Microscope size={18} color="#38bdf8" /> Forensic Submission Analyzer (Python + Java + AST/LLM)
          </h2>
          <span style={{ fontSize: "0.78rem", color: "var(--text-secondary)" }}>
            Load a sample failing OA or paste your own code
          </span>
        </div>

        <div className="preset-row">
          {SUBMISSION_PRESETS.map((preset) => (
            <button
              key={preset.name}
              type="button"
              className="preset-chip"
              onClick={() => loadPreset(preset)}
            >
              <Sparkles size={12} style={{ verticalAlign: "middle", marginRight: 5, color: "#38bdf8" }} />
              {preset.name}
            </button>
          ))}
        </div>

        {error && <div className="alert-error">{error}</div>}

        <form onSubmit={handleSubmit}>
          <div className="form-grid" style={{ marginBottom: 12 }}>
            <div className="field">
              <label>Problem Title</label>
              <input
                value={form.title}
                onChange={(e) => updateField("title", e.target.value)}
                required
              />
            </div>

            <div className="field">
              <label>Company / Assessment Tag</label>
              <input
                value={form.companyTag}
                onChange={(e) => updateField("companyTag", e.target.value)}
              />
            </div>

            <div className="field">
              <label>DSA Topic</label>
              <input
                value={form.topic}
                onChange={(e) => updateField("topic", e.target.value)}
                required
              />
            </div>

            <div className="field">
              <label>Language</label>
              <select
                value={form.language}
                onChange={(e) => updateField("language", e.target.value)}
              >
                <option value="PYTHON">Python</option>
                <option value="JAVA">Java</option>
              </select>
            </div>

            <div className="field">
              <label>OA Verdict</label>
              <select
                value={form.verdict}
                onChange={(e) => updateField("verdict", e.target.value)}
              >
                <option value="WRONG_ANSWER">WRONG_ANSWER</option>
                <option value="TIME_LIMIT_EXCEEDED">TIME_LIMIT_EXCEEDED</option>
                <option value="RUNTIME_ERROR">RUNTIME_ERROR</option>
                <option value="COMPILATION_ERROR">COMPILATION_ERROR</option>
              </select>
            </div>

            <div className="field">
              <label>Expected Optimal Complexity</label>
              <input
                value={form.expectedComplexity}
                onChange={(e) => updateField("expectedComplexity", e.target.value)}
              />
            </div>

            <div className="field">
              <label>Passed Tests / Total Tests</label>
              <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: 8 }}>
                <input
                  type="number"
                  min={0}
                  value={form.passedTests}
                  onChange={(e) => updateField("passedTests", e.target.value)}
                />
                <input
                  type="number"
                  min={1}
                  value={form.totalTests}
                  onChange={(e) => updateField("totalTests", e.target.value)}
                />
              </div>
            </div>

            <div className="field">
              <label>Constraints</label>
              <input
                value={form.constraintsText}
                onChange={(e) => updateField("constraintsText", e.target.value)}
              />
            </div>
          </div>

          <div className="field" style={{ marginBottom: 12 }}>
            <label>Problem Statement</label>
            <textarea
              rows={2}
              value={form.problemStatement}
              onChange={(e) => updateField("problemStatement", e.target.value)}
              required
            />
          </div>

          <div className="field" style={{ marginBottom: 14 }}>
            <label>Submitted Code ({form.language})</label>
            <textarea
              className="code-input"
              rows={11}
              value={form.submittedCode}
              onChange={(e) => updateField("submittedCode", e.target.value)}
              required
            />
          </div>

          <div style={{ display: "flex", justifyContent: "flex-end" }}>
            <button type="submit" className="btn btn-primary" disabled={submitting}>
              <Play size={15} />
              {submitting ? "Running Code Analysis..." : "Analyze Submission & Update Practice Plan"}
            </button>
          </div>
        </form>
      </div>

      {latestResult && (
        <div>
          <h3 style={{ margin: "0 0 12px", fontSize: "1rem", color: "#38bdf8" }}>
            Latest Forensic Diagnosis
          </h3>
          <ForensicReport submission={latestResult} />
        </div>
      )}
    </div>
  );
}
