import React, { useState } from "react";
import { CheckCircle2, Circle, Clock, ListChecks, RefreshCw, Target } from "lucide-react";
import { CategoryBadge } from "./ForensicReport";

export default function PracticePlanTab({ plan, onGenerate, onUpdateStatus }) {
  const [generating, setGenerating] = useState(false);
  const [updatingId, setUpdatingId] = useState(null);

  const handleGenerate = async () => {
    setGenerating(true);
    try {
      await onGenerate();
    } finally {
      setGenerating(false);
    }
  };

  const handleStatusChange = async (itemId, nextStatus) => {
    setUpdatingId(itemId);
    try {
      await onUpdateStatus(itemId, nextStatus);
    } finally {
      setUpdatingId(null);
    }
  };

  if (!plan) return null;

  const progressPct =
    plan.totalCount > 0 ? Math.round((plan.completedCount / plan.totalCount) * 100) : 0;

  return (
    <div>
      {/* Plan Header */}
      <div className="card" style={{ marginBottom: 18 }}>
        <div className="card-header" style={{ alignItems: "flex-start" }}>
          <div>
            <div style={{ display: "flex", alignItems: "center", gap: 8, color: "#38bdf8", fontSize: "0.8rem", fontWeight: 600, marginBottom: 5 }}>
              <Target size={15} /> PERSONALIZED RECOVERY ROADMAP
            </div>
            <h2 style={{ margin: 0, fontSize: "1.22rem" }}>{plan.title}</h2>
            <p style={{ margin: "8px 0 0", color: "var(--text-secondary)", fontSize: "0.88rem", lineHeight: 1.5 }}>
              {plan.focusSummary}
            </p>
          </div>

          <button className="btn btn-primary" disabled={generating} onClick={handleGenerate}>
            <RefreshCw size={15} />
            {generating ? "Regenerating..." : "Regenerate Plan"}
          </button>
        </div>

        <div style={{ marginTop: 12 }}>
          <div style={{ display: "flex", justifyContent: "space-between", fontSize: "0.8rem", color: "var(--text-secondary)", marginBottom: 6 }}>
            <span>Drill Completion ({plan.completedCount} of {plan.totalCount} modules)</span>
            <strong style={{ color: "#22c55e" }}>{progressPct}%</strong>
          </div>
          <div className="progress-track">
            <div className="progress-fill" style={{ width: `${progressPct}%`, background: "#22c55e" }} />
          </div>
        </div>
      </div>

      {/* Prioritized Drills */}
      {(plan.items || []).map((item) => (
        <div key={item.id} className="drill-card">
          <div style={{ display: "flex", justifyContent: "space-between", alignItems: "flex-start", gap: 12, flexWrap: "wrap", marginBottom: 10 }}>
            <div>
              <div style={{ display: "flex", alignItems: "center", gap: 9, flexWrap: "wrap", marginBottom: 6 }}>
                <span
                  style={{
                    background: "var(--accent-soft)",
                    color: "#38bdf8",
                    border: "1px solid rgba(56, 189, 248, 0.35)",
                    borderRadius: 7,
                    padding: "2px 8px",
                    fontSize: "0.76rem",
                    fontWeight: 700,
                  }}
                >
                  PRIORITY #{item.priorityRank}
                </span>
                <CategoryBadge category={item.weaknessCategory} />
                <span style={{ fontSize: "0.78rem", color: "var(--text-muted)" }}>
                  Topic: <strong style={{ color: "var(--text-primary)" }}>{item.topic}</strong> • {item.recurrenceCount} recurring {item.recurrenceCount === 1 ? "mistake" : "mistakes"}
                </span>
              </div>
              <h3 style={{ margin: 0, fontSize: "1.05rem" }}>{item.drillTitle}</h3>
            </div>

            <div style={{ display: "flex", gap: 6 }}>
              {[
                { key: "PENDING", label: "Pending", icon: Circle },
                { key: "IN_PROGRESS", label: "In Progress", icon: Clock },
                { key: "COMPLETED", label: "Completed", icon: CheckCircle2 },
              ].map(({ key, label, icon: Icon }) => {
                const active = item.status === key;
                return (
                  <button
                    key={key}
                    className={`btn btn-sm ${active ? "btn-primary" : ""}`}
                    disabled={updatingId === item.id}
                    onClick={() => handleStatusChange(item.id, key)}
                  >
                    <Icon size={13} />
                    {label}
                  </button>
                );
              })}
            </div>
          </div>

          <p style={{ margin: "0 0 14px", fontSize: "0.87rem", color: "var(--text-secondary)", lineHeight: 1.5 }}>
            {item.rationale}
          </p>

          <div className="grid-2" style={{ marginBottom: 0 }}>
            <div style={{ background: "var(--bg-code)", border: "1px solid var(--border-subtle)", borderRadius: 10, padding: "12px 14px" }}>
              <div style={{ display: "flex", alignItems: "center", gap: 7, fontSize: "0.82rem", fontWeight: 600, color: "#38bdf8", marginBottom: 8 }}>
                <ListChecks size={15} /> Pre-Submit Verification Checklist
              </div>
              {(item.checklist || []).map((step, i) => (
                <div key={i} className="checklist-item">
                  <CheckCircle2 size={14} color="#22c55e" style={{ flexShrink: 0, marginTop: 2 }} />
                  <span>{step}</span>
                </div>
              ))}
            </div>

            <div>
              <div style={{ fontSize: "0.82rem", fontWeight: 600, color: "#a78bfa", marginBottom: 4 }}>
                Targeted Practice Problems
              </div>
              <div className="problem-chip-grid">
                {(item.recommendedProblems || []).map((prob, idx) => (
                  <div key={idx} className="problem-card">
                    <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: 4 }}>
                      <strong style={{ fontSize: "0.85rem" }}>{prob.title}</strong>
                      <span style={{ fontSize: "0.7rem", color: "#38bdf8", fontWeight: 600 }}>{prob.difficulty}</span>
                    </div>
                    <div style={{ fontSize: "0.77rem", color: "#86efac", marginBottom: 3 }}>
                      Target: {prob.target}
                    </div>
                    <div style={{ fontSize: "0.75rem", color: "var(--text-muted)" }}>
                      Watch out: {prob.trap}
                    </div>
                  </div>
                ))}
              </div>
            </div>
          </div>
        </div>
      ))}
    </div>
  );
}
