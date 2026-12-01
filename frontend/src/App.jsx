import React, { useCallback, useEffect, useState } from "react";
import { FolderSearch, LayoutDashboard, Microscope, ShieldAlert, Target } from "lucide-react";
import { api } from "./api";
import OverviewTab from "./components/OverviewTab";
import AnalyzerLabTab from "./components/AnalyzerLabTab";
import CaseFilesTab from "./components/CaseFilesTab";
import PracticePlanTab from "./components/PracticePlanTab";

export default function App() {
  const [activeTab, setActiveTab] = useState("overview");
  const [dashboard, setDashboard] = useState(null);
  const [submissions, setSubmissions] = useState([]);
  const [practicePlan, setPracticePlan] = useState(null);
  const [selectedCaseId, setSelectedCaseId] = useState(null);
  const [categoryFilter, setCategoryFilter] = useState("");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const refreshAll = useCallback(async () => {
    setError("");
    try {
      const [dashData, subsData, planData] = await Promise.all([
        api.getDashboard(1),
        api.listSubmissions(),
        api.getPracticePlan(1),
      ]);
      setDashboard(dashData);
      setSubmissions(subsData);
      setPracticePlan(planData);
      if (subsData?.length > 0 && !selectedCaseId) {
        setSelectedCaseId(subsData[0].id);
      }
    } catch (err) {
      setError(err.message || "Unable to connect to OA Detective backend.");
    } finally {
      setLoading(false);
    }
  }, [selectedCaseId]);

  useEffect(() => {
    refreshAll();
  }, [refreshAll]);

  const handleAnalyzed = async (newSub) => {
    await refreshAll();
    if (newSub?.id) setSelectedCaseId(newSub.id);
  };

  const handleSelectCategoryFilter = (cat) => {
    setCategoryFilter(cat);
    setActiveTab("cases");
  };

  const handleInspectSubmission = (id) => {
    setSelectedCaseId(id);
    setCategoryFilter("");
    setActiveTab("cases");
  };

  const handleReanalyze = async (id) => {
    await api.reanalyzeSubmission(id);
    await refreshAll();
  };

  const handleDelete = async (id) => {
    await api.deleteSubmission(id);
    setSelectedCaseId(null);
    await refreshAll();
  };

  const handleGeneratePlan = async () => {
    const updated = await api.generatePracticePlan(1);
    setPracticePlan(updated);
  };

  const handleUpdatePlanStatus = async (itemId, status) => {
    await api.updatePlanItemStatus(itemId, status);
    const updated = await api.getPracticePlan(1);
    setPracticePlan(updated);
  };

  return (
    <div className="app-shell">
      <header className="topbar">
        <div className="brand">
          <div className="brand-icon">
            <ShieldAlert size={22} />
          </div>
          <div>
            <h1>OA Detective</h1>
            <p>Online Assessment Weakness Analyzer &amp; Targeted Practice Engine</p>
          </div>
        </div>

        <nav className="nav-tabs" aria-label="Main navigation">
          <button
            className={`nav-tab ${activeTab === "overview" ? "active" : ""}`}
            onClick={() => setActiveTab("overview")}
          >
            <LayoutDashboard size={15} /> Overview
          </button>
          <button
            className={`nav-tab ${activeTab === "analyzer" ? "active" : ""}`}
            onClick={() => setActiveTab("analyzer")}
          >
            <Microscope size={15} /> Forensic Analyzer
          </button>
          <button
            className={`nav-tab ${activeTab === "cases" ? "active" : ""}`}
            onClick={() => setActiveTab("cases")}
          >
            <FolderSearch size={15} /> Case Files ({submissions.length})
          </button>
          <button
            className={`nav-tab ${activeTab === "plan" ? "active" : ""}`}
            onClick={() => setActiveTab("plan")}
          >
            <Target size={15} /> Practice Plan
          </button>
        </nav>

        <div className="student-pill">
          <span className="student-dot" />
          <span>
            <strong>{dashboard?.studentName || "Alex Rivera"}</strong> • {dashboard?.targetRole || "SWE New Grad"}
          </span>
        </div>
      </header>

      {error && <div className="alert-error">{error}</div>}

      {loading ? (
        <div className="card" style={{ textAlign: "center", padding: 40, color: "var(--text-secondary)" }}>
          Loading forensic case history &amp; weakness analytics...
        </div>
      ) : (
        <>
          {activeTab === "overview" && (
            <OverviewTab
              dashboard={dashboard}
              practicePlan={practicePlan}
              onSelectCategoryFilter={handleSelectCategoryFilter}
              onInspectSubmission={handleInspectSubmission}
              onNavigateTab={setActiveTab}
            />
          )}

          {activeTab === "analyzer" && (
            <AnalyzerLabTab onAnalyzed={handleAnalyzed} />
          )}

          {activeTab === "cases" && (
            <CaseFilesTab
              submissions={submissions}
              selectedId={selectedCaseId}
              onSelectId={setSelectedCaseId}
              categoryFilter={categoryFilter}
              onCategoryFilterChange={setCategoryFilter}
              onReanalyze={handleReanalyze}
              onDelete={handleDelete}
            />
          )}

          {activeTab === "plan" && (
            <PracticePlanTab
              plan={practicePlan}
              onGenerate={handleGeneratePlan}
              onUpdateStatus={handleUpdatePlanStatus}
            />
          )}
        </>
      )}
    </div>
  );
}
