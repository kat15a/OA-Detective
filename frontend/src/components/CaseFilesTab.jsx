import React, { useMemo, useState } from "react";
import { Filter, RefreshCw, Search, Trash2 } from "lucide-react";
import { CATEGORY_META } from "../constants";
import ForensicReport, { CategoryBadge } from "./ForensicReport";

export default function CaseFilesTab({
  submissions,
  selectedId,
  onSelectId,
  categoryFilter,
  onCategoryFilterChange,
  onReanalyze,
  onDelete,
}) {
  const [search, setSearch] = useState("");
  const [langFilter, setLangFilter] = useState("");
  const [busyId, setBusyId] = useState(null);

  const filtered = useMemo(() => {
    return (submissions || []).filter((s) => {
      if (categoryFilter && s.analysis?.primaryCategory !== categoryFilter) return false;
      if (langFilter && s.language !== langFilter) return false;
      if (search.trim()) {
        const q = search.toLowerCase();
        const hay = `${s.title} ${s.companyTag} ${s.topic}`.toLowerCase();
        if (!hay.includes(q)) return false;
      }
      return true;
    });
  }, [submissions, categoryFilter, langFilter, search]);

  const activeSubmission =
    filtered.find((s) => s.id === selectedId) || filtered[0] || null;

  const handleReanalyze = async (id) => {
    setBusyId(id);
    try {
      await onReanalyze(id);
    } finally {
      setBusyId(null);
    }
  };

  const handleDelete = async (id) => {
    setBusyId(id);
    try {
      await onDelete(id);
    } finally {
      setBusyId(null);
    }
  };

  return (
    <div>
      {/* Filter Bar */}
      <div className="card" style={{ marginBottom: 18 }}>
        <div style={{ display: "flex", gap: 12, flexWrap: "wrap", alignItems: "center" }}>
          <div style={{ display: "flex", alignItems: "center", gap: 8, flex: "1 1 240px", background: "var(--bg-code)", border: "1px solid var(--border-subtle)", borderRadius: 8, padding: "7px 11px" }}>
            <Search size={15} color="#64748b" />
            <input
              style={{ background: "transparent", border: "none", outline: "none", color: "var(--text-primary)", width: "100%", fontSize: "0.86rem" }}
              placeholder="Filter by problem title, company, or topic..."
              value={search}
              onChange={(e) => setSearch(e.target.value)}
            />
          </div>

          <div style={{ display: "flex", alignItems: "center", gap: 8 }}>
            <Filter size={15} color="#94a3b8" />
            <select
              value={categoryFilter}
              onChange={(e) => onCategoryFilterChange(e.target.value)}
              style={{ background: "var(--bg-code)", border: "1px solid var(--border-subtle)", borderRadius: 8, padding: "8px 10px", color: "var(--text-primary)", fontSize: "0.84rem" }}
            >
              <option value="">All 5 Categories</option>
              {Object.entries(CATEGORY_META).map(([key, meta]) => (
                <option key={key} value={key}>{meta.label}</option>
              ))}
            </select>

            <select
              value={langFilter}
              onChange={(e) => setLangFilter(e.target.value)}
              style={{ background: "var(--bg-code)", border: "1px solid var(--border-subtle)", borderRadius: 8, padding: "8px 10px", color: "var(--text-primary)", fontSize: "0.84rem" }}
            >
              <option value="">All Languages</option>
              <option value="PYTHON">Python</option>
              <option value="JAVA">Java</option>
            </select>
          </div>
        </div>
      </div>

      <div className="split-pane">
        {/* Case list */}
        <div className="card" style={{ padding: 12 }}>
          <div style={{ fontSize: "0.8rem", color: "var(--text-muted)", padding: "2px 4px 10px" }}>
            Showing {filtered.length} case {filtered.length === 1 ? "file" : "files"}
          </div>
          <div style={{ display: "flex", flexDirection: "column", gap: 9 }}>
            {filtered.map((s) => (
              <div
                key={s.id}
                className={`case-item ${activeSubmission?.id === s.id ? "selected" : ""}`}
                onClick={() => onSelectId(s.id)}
              >
                <div style={{ display: "flex", justifyContent: "space-between", alignItems: "flex-start", gap: 8, marginBottom: 6 }}>
                  <strong style={{ fontSize: "0.88rem" }}>{s.title}</strong>
                  <span style={{ fontSize: "0.73rem", color: "var(--text-muted)", whiteSpace: "nowrap" }}>
                    {s.language}
                  </span>
                </div>
                <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", gap: 6, flexWrap: "wrap" }}>
                  {s.analysis && <CategoryBadge category={s.analysis.primaryCategory} />}
                  <span style={{ fontSize: "0.76rem", color: "var(--text-secondary)" }}>
                    {s.companyTag} • {s.passedTests}/{s.totalTests}
                  </span>
                </div>
              </div>
            ))}
            {filtered.length === 0 && (
              <div style={{ padding: 20, textAlign: "center", color: "var(--text-muted)", fontSize: "0.85rem" }}>
                No matching assessment cases.
              </div>
            )}
          </div>
        </div>

        {/* Active inspection */}
        <div>
          {activeSubmission ? (
            <div>
              <div style={{ display: "flex", justifyContent: "flex-end", gap: 8, marginBottom: 10 }}>
                <button
                  className="btn btn-sm"
                  disabled={busyId === activeSubmission.id}
                  onClick={() => handleReanalyze(activeSubmission.id)}
                >
                  <RefreshCw size={13} />
                  {busyId === activeSubmission.id ? "Re-analyzing..." : "Re-analyze Case"}
                </button>
                <button
                  className="btn btn-sm btn-danger"
                  disabled={busyId === activeSubmission.id}
                  onClick={() => handleDelete(activeSubmission.id)}
                >
                  <Trash2 size={13} />
                  Delete
                </button>
              </div>
              <ForensicReport submission={activeSubmission} />
            </div>
          ) : (
            <div className="card" style={{ color: "var(--text-muted)" }}>
              Select a submission from the left to inspect its forensic report.
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
