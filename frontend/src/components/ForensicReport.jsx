import React from "react";
import { AlertTriangle, Bug, CheckCircle2, Cpu, FileWarning, Wrench } from "lucide-react";
import { CATEGORY_META, VERDICT_META } from "../constants";

export function CategoryBadge({ category }) {
  const meta = CATEGORY_META[category] || {
    label: category || "Unknown",
    color: "#94a3b8",
    bg: "rgba(148,163,184,0.14)",
    border: "rgba(148,163,184,0.35)",
  };
  return (
    <span
      className="cat-badge"
      style={{
        color: meta.color,
        background: meta.bg,
        borderColor: meta.border,
      }}
    >
      <span
        style={{
          width: 7,
          height: 7,
          borderRadius: "50%",
          background: meta.color,
        }}
      />
      {meta.label}
    </span>
  );
}

export default function ForensicReport({ submission }) {
  if (!submission) return null;
  const analysis = submission.analysis;
  const verdictMeta = VERDICT_META[submission.verdict] || {
    label: submission.verdict,
    color: "#94a3b8",
  };

  const lines = (submission.submittedCode || "").split("\n");
  const annotationsByLine = {};
  (analysis?.lineAnnotations || []).forEach((ann) => {
    const ln = Number(ann.line) || 1;
    if (!annotationsByLine[ln]) annotationsByLine[ln] = [];
    annotationsByLine[ln].push(ann);
  });

  const passPct =
    submission.totalTests > 0
      ? Math.round((submission.passedTests / submission.totalTests) * 100)
      : 0;

  return (
    <div style={{ display: "flex", flexDirection: "column", gap: 16 }}>
      <div className="card">
        <div className="card-header" style={{ alignItems: "flex-start" }}>
          <div>
            <div style={{ display: "flex", gap: 8, alignItems: "center", flexWrap: "wrap", marginBottom: 6 }}>
              <span style={{ fontSize: "0.78rem", color: "#38bdf8", fontWeight: 600 }}>
                {submission.companyTag} • {submission.platform}
              </span>
              <span style={{ fontSize: "0.78rem", color: "var(--text-muted)" }}>
                {submission.topic} • {submission.language}
              </span>
            </div>
            <h2 style={{ margin: 0, fontSize: "1.2rem" }}>{submission.title}</h2>
          </div>

          <div style={{ textAlign: "right" }}>
            <div style={{ fontWeight: 700, color: verdictMeta.color, fontSize: "0.9rem" }}>
              {verdictMeta.label} ({submission.passedTests}/{submission.totalTests})
            </div>
            <div style={{ fontSize: "0.76rem", color: "var(--text-muted)", marginTop: 2 }}>
              {passPct}% tests passed {submission.runtimeMs ? `• ${submission.runtimeMs} ms` : ""}
            </div>
          </div>
        </div>

        {analysis ? (
          <>
            <div
              style={{
                display: "flex",
                flexWrap: "wrap",
                gap: 10,
                alignItems: "center",
                marginBottom: 14,
              }}
            >
              <CategoryBadge category={analysis.primaryCategory} />
              {analysis.secondaryCategory && (
                <>
                  <span style={{ fontSize: "0.78rem", color: "var(--text-muted)" }}>+ Secondary:</span>
                  <CategoryBadge category={analysis.secondaryCategory} />
                </>
              )}
              <span className="cat-badge" style={{ background: "var(--bg-code)", borderColor: "var(--border-subtle)", color: "var(--text-secondary)" }}>
                <Cpu size={13} />
                Detected: <strong style={{ color: "#f8fafc" }}>{analysis.detectedComplexity}</strong>
                &nbsp;vs Target: <strong style={{ color: "#38bdf8" }}>{submission.expectedComplexity}</strong>
              </span>
              <span className="cat-badge" style={{ background: "var(--bg-code)", borderColor: "var(--border-subtle)", color: "var(--text-secondary)" }}>
                Confidence: <strong style={{ color: "#22c55e" }}>{Math.round((analysis.confidenceScore || 0.85) * 100)}%</strong>
              </span>
              <span style={{ fontSize: "0.74rem", color: "var(--text-muted)", marginLeft: "auto" }}>
                Engine: {analysis.analysisSource}
              </span>
            </div>

            <div
              style={{
                background: "rgba(244, 63, 94, 0.08)",
                border: "1px solid rgba(244, 63, 94, 0.28)",
                borderRadius: 10,
                padding: "12px 14px",
                marginBottom: 14,
              }}
            >
              <div style={{ display: "flex", alignItems: "center", gap: 7, fontWeight: 600, fontSize: "0.84rem", color: "#fda4af", marginBottom: 4 }}>
                <AlertTriangle size={15} /> Exact Root Cause
              </div>
              <div style={{ fontSize: "0.88rem", lineHeight: 1.5, color: "var(--text-primary)" }}>
                {analysis.rootCauseSummary}
              </div>
            </div>

            <div
              style={{
                background: "rgba(34, 197, 94, 0.08)",
                border: "1px solid rgba(34, 197, 94, 0.28)",
                borderRadius: 10,
                padding: "12px 14px",
              }}
            >
              <div style={{ display: "flex", alignItems: "center", gap: 7, fontWeight: 600, fontSize: "0.84rem", color: "#86efac", marginBottom: 4 }}>
                <Wrench size={15} /> Recommended Fix
              </div>
              <div style={{ fontSize: "0.88rem", lineHeight: 1.5, color: "var(--text-primary)" }}>
                {analysis.suggestedFix}
              </div>
            </div>
          </>
        ) : (
          <div style={{ color: "var(--text-muted)", fontSize: "0.86rem" }}>
            No forensic analysis attached yet.
          </div>
        )}
      </div>

      {/* Annotated Code Viewer */}
      <div className="card">
        <div className="card-header">
          <h3 className="card-title">
            <Bug size={16} color="#38bdf8" /> Line-by-Line Code Forensics
          </h3>
          <span style={{ fontSize: "0.78rem", color: "var(--text-muted)" }}>
            Constraints: {submission.constraintsText}
          </span>
        </div>

        <div className="code-viewer">
          {lines.map((lnText, idx) => {
            const lineNum = idx + 1;
            const anns = annotationsByLine[lineNum] || [];
            return (
              <React.Fragment key={lineNum}>
                <div className={`code-line ${anns.length > 0 ? "annotated" : ""}`}>
                  <span className="line-num">{lineNum}</span>
                  <code style={{ whiteSpace: "pre-wrap", wordBreak: "break-word" }}>{lnText || " "}</code>
                </div>
                {anns.map((ann, aIdx) => (
                  <div key={aIdx} className="line-annotation-banner">
                    <strong>[{ann.severity || "HIGH"} • {CATEGORY_META[ann.category]?.short || ann.category}]</strong>{" "}
                    {ann.message}
                  </div>
                ))}
              </React.Fragment>
            );
          })}
        </div>
      </div>

      {/* Adversarial Failing Test Cases */}
      {analysis?.failingTestCases?.length > 0 && (
        <div className="card">
          <div className="card-header">
            <h3 className="card-title">
              <FileWarning size={16} color="#f59e0b" /> Adversarial Failing Test Cases
            </h3>
          </div>
          <div style={{ display: "grid", gap: 10 }}>
            {analysis.failingTestCases.map((tc, i) => (
              <div
                key={i}
                style={{
                  background: "var(--bg-code)",
                  border: "1px solid var(--border-subtle)",
                  borderRadius: 9,
                  padding: "11px 13px",
                  fontSize: "0.83rem",
                }}
              >
                <div style={{ marginBottom: 4 }}>
                  <strong style={{ color: "#38bdf8" }}>Input:</strong> <code>{tc.input}</code>
                </div>
                <div style={{ display: "flex", gap: 16, flexWrap: "wrap", color: "var(--text-secondary)", marginBottom: 4 }}>
                  <span>
                    <CheckCircle2 size={13} style={{ verticalAlign: "middle", color: "#22c55e", marginRight: 4 }} />
                    <strong>Expected:</strong> {tc.expected}
                  </span>
                  <span>
                    <AlertTriangle size={13} style={{ verticalAlign: "middle", color: "#f43f5e", marginRight: 4 }} />
                    <strong>Actual:</strong> {tc.actual_behavior}
                  </span>
                </div>
                <div style={{ color: "var(--text-muted)", fontSize: "0.8rem" }}>{tc.reason}</div>
              </div>
            ))}
          </div>
        </div>
      )}
    </div>
  );
}
