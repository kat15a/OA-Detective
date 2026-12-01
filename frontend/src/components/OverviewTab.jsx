import React from "react";
import { Activity, AlertCircle, BarChart3, CheckSquare, Flame, Layers, TrendingUp } from "lucide-react";
import { CATEGORY_META } from "../constants";
import { CategoryBadge } from "./ForensicReport";

export default function OverviewTab({
  dashboard,
  practicePlan,
  onSelectCategoryFilter,
  onInspectSubmission,
  onNavigateTab,
}) {
  if (!dashboard) return null;

  const maxCount = Math.max(1, ...dashboard.categoryBreakdown.map((c) => c.count));
  const trend = dashboard.passRateTrend || [];

  return (
    <div>
      {/* KPI Cards */}
      <div className="kpi-grid">
        <div className="card">
          <div className="kpi-label">OA Cases Analyzed</div>
          <div className="kpi-value">{dashboard.totalSubmissions}</div>
          <div className="kpi-sub">
            {Object.entries(dashboard.languageBreakdown || {})
              .map(([lang, cnt]) => `${lang}: ${cnt}`)
              .join(" • ") || "Python & Java"}
          </div>
        </div>

        <div className="card">
          <div className="kpi-label">Avg Test Pass Rate</div>
          <div className="kpi-value" style={{ color: dashboard.averageTestPassRate >= 70 ? "#22c55e" : "#f59e0b" }}>
            {dashboard.averageTestPassRate}%
          </div>
          <div className="kpi-sub">Across all submitted OA test suites</div>
        </div>

        <div className="card">
          <div className="kpi-label">Primary Failure Driver</div>
          <div style={{ marginTop: 4, marginBottom: 6 }}>
            <CategoryBadge category={dashboard.topWeaknessCategory} />
          </div>
          <div className="kpi-sub">Highest weighted recurrence across OAs</div>
        </div>

        <div className="card">
          <div className="kpi-label">Targeted Practice Progress</div>
          <div className="kpi-value" style={{ color: "#38bdf8" }}>
            {practicePlan ? `${practicePlan.completedCount}/${practicePlan.totalCount}` : "0/0"}
          </div>
          <div className="kpi-sub">
            <button
              className="btn btn-sm"
              style={{ marginTop: 4 }}
              onClick={() => onNavigateTab("plan")}
            >
              Open Practice Plan
            </button>
          </div>
        </div>
      </div>

      {/* Category Distribution + Pass Rate Trend */}
      <div className="grid-2">
        <div className="card">
          <div className="card-header">
            <h3 className="card-title">
              <BarChart3 size={17} color="#38bdf8" /> 5-Category Mistake Classification
            </h3>
            <span style={{ fontSize: "0.78rem", color: "var(--text-muted)" }}>Click a category to inspect cases</span>
          </div>

          <div style={{ display: "flex", flexDirection: "column", gap: 14 }}>
            {dashboard.categoryBreakdown.map((item) => {
              const meta = CATEGORY_META[item.category] || { color: "#38bdf8" };
              const widthPct = Math.round((item.count / maxCount) * 100);
              return (
                <div
                  key={item.category}
                  onClick={() => onSelectCategoryFilter(item.category)}
                  style={{ cursor: "pointer" }}
                >
                  <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: 5 }}>
                    <div style={{ display: "flex", alignItems: "center", gap: 8 }}>
                      <CategoryBadge category={item.category} />
                      <span style={{ fontSize: "0.78rem", color: "var(--text-muted)" }}>
                        {item.count} {item.count === 1 ? "case" : "cases"}
                      </span>
                    </div>
                    <span style={{ fontWeight: 700, fontSize: "0.86rem", color: meta.color }}>
                      {item.percentage}%
                    </span>
                  </div>
                  <div className="progress-track">
                    <div
                      className="progress-fill"
                      style={{ width: `${widthPct}%`, background: meta.color }}
                    />
                  </div>
                  <div style={{ fontSize: "0.77rem", color: "var(--text-muted)", marginTop: 4 }}>
                    {item.description}
                  </div>
                </div>
              );
            })}
          </div>
        </div>

        {/* SVG Pass-Rate Timeline */}
        <div className="card">
          <div className="card-header">
            <h3 className="card-title">
              <TrendingUp size={17} color="#22c55e" /> Assessment Pass-Rate Timeline
            </h3>
            <span style={{ fontSize: "0.78rem", color: "var(--text-muted)" }}>Chronological OA %</span>
          </div>

          {trend.length > 0 ? (
            <div>
              <svg viewBox="0 0 540 210" style={{ width: "100%", height: "auto", display: "block" }}>
                {[0, 25, 50, 75, 100].map((val) => {
                  const y = 175 - (val / 100) * 145;
                  return (
                    <g key={val}>
                      <line x1="42" y1={y} x2="520" y2={y} stroke="#1f2c46" strokeDasharray="4 4" />
                      <text x="6" y={y + 4} fill="#64748b" fontSize="11">
                        {val}%
                      </text>
                    </g>
                  );
                })}
                {trend.length > 1 && (
                  <polyline
                    fill="none"
                    stroke="#38bdf8"
                    strokeWidth="2.5"
                    points={trend
                      .map((pt, i) => {
                        const x = 56 + (i * 445) / Math.max(1, trend.length - 1);
                        const y = 175 - (pt.passRate / 100) * 145;
                        return `${x},${y}`;
                      })
                      .join(" ")}
                  />
                )}
                {trend.map((pt, i) => {
                  const x = 56 + (i * 445) / Math.max(1, trend.length - 1);
                  const y = 175 - (pt.passRate / 100) * 145;
                  const dotColor = CATEGORY_META[pt.primaryCategory]?.color || "#38bdf8";
                  return (
                    <g key={pt.submissionId || i}>
                      <circle cx={x} cy={y} r="6" fill={dotColor} stroke="#080c15" strokeWidth="2" />
                      <text x={x} y="198" textAnchor="middle" fill="#94a3b8" fontSize="10">
                        {pt.companyTag.replace(" OA", "")}
                      </text>
                    </g>
                  );
                })}
              </svg>

              <div style={{ marginTop: 12, display: "flex", flexWrap: "wrap", gap: 10 }}>
                {Object.entries(CATEGORY_META).map(([key, meta]) => (
                  <span key={key} style={{ display: "inline-flex", alignItems: "center", gap: 5, fontSize: "0.75rem", color: "var(--text-secondary)" }}>
                    <span style={{ width: 8, height: 8, borderRadius: "50%", background: meta.color }} />
                    {meta.short}
                  </span>
                ))}
              </div>
            </div>
          ) : (
            <p style={{ color: "var(--text-muted)" }}>No timeline data yet.</p>
          )}
        </div>
      </div>

      {/* Topic x Weakness Heatmap + Recent Cases */}
      <div className="grid-2">
        <div className="card">
          <div className="card-header">
            <h3 className="card-title">
              <Layers size={17} color="#a78bfa" /> Topic × Weakness Matrix
            </h3>
          </div>
          <div style={{ overflowX: "auto" }}>
            <table className="heatmap-table">
              <thead>
                <tr>
                  <th>Topic</th>
                  <th>Pass %</th>
                  <th>Logic</th>
                  <th>Edge</th>
                  <th>Time</th>
                  <th>Impl</th>
                  <th>Incomp</th>
                </tr>
              </thead>
              <tbody>
                {(dashboard.topicMatrix || []).map((row) => {
                  const cats = row.categoryCounts || {};
                  const cell = (key, color) => {
                    const v = cats[key] || 0;
                    return (
                      <span
                        className="heat-cell"
                        style={{
                          background: v > 0 ? `${color}28` : "rgba(148,163,184,0.06)",
                          color: v > 0 ? color : "#475569",
                          border: v > 0 ? `1px solid ${color}66` : "1px solid transparent",
                        }}
                      >
                        {v}
                      </span>
                    );
                  };
                  return (
                    <tr key={row.topic}>
                      <td style={{ fontWeight: 600 }}>{row.topic}</td>
                      <td>{row.avgPassRate}%</td>
                      <td>{cell("LOGIC_ERROR", CATEGORY_META.LOGIC_ERROR.color)}</td>
                      <td>{cell("EDGE_CASE", CATEGORY_META.EDGE_CASE.color)}</td>
                      <td>{cell("TIME_COMPLEXITY", CATEGORY_META.TIME_COMPLEXITY.color)}</td>
                      <td>{cell("IMPLEMENTATION_BUG", CATEGORY_META.IMPLEMENTATION_BUG.color)}</td>
                      <td>{cell("INCOMPLETE_SOLUTION", CATEGORY_META.INCOMPLETE_SOLUTION.color)}</td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        </div>

        <div className="card">
          <div className="card-header">
            <h3 className="card-title">
              <Flame size={17} color="#f59e0b" /> Recent Diagnosed Submissions
            </h3>
            <button className="btn btn-sm" onClick={() => onNavigateTab("cases")}>
              View All
            </button>
          </div>

          <div style={{ display: "flex", flexDirection: "column", gap: 10 }}>
            {(dashboard.recentSubmissions || []).map((sub) => (
              <div
                key={sub.id}
                className="case-item"
                onClick={() => onInspectSubmission(sub.id)}
              >
                <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", gap: 8, marginBottom: 4 }}>
                  <strong style={{ fontSize: "0.9rem" }}>{sub.title}</strong>
                  {sub.analysis && <CategoryBadge category={sub.analysis.primaryCategory} />}
                </div>
                <div style={{ display: "flex", justifyContent: "space-between", fontSize: "0.78rem", color: "var(--text-secondary)" }}>
                  <span>{sub.companyTag} • {sub.language} • {sub.topic}</span>
                  <span>{sub.passedTests}/{sub.totalTests} passed</span>
                </div>
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}
