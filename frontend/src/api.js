const API_BASE = import.meta.env.VITE_API_BASE || "/api";

async function request(path, options = {}) {
  const res = await fetch(`${API_BASE}${path}`, {
    headers: {
      "Content-Type": "application/json",
      ...(options.headers || {}),
    },
    ...options,
  });

  if (!res.ok) {
    let message = `Request failed (${res.status})`;
    try {
      const data = await res.json();
      if (data?.error) message = data.error;
    } catch {
      // ignore non-JSON error
    }
    throw new Error(message);
  }

  if (res.status === 204) return null;
  return res.json();
}

export const api = {
  getDashboard: (studentId = 1) => request(`/dashboard?studentId=${studentId}`),

  listSubmissions: (params = {}) => {
    const search = new URLSearchParams({ studentId: "1" });
    Object.entries(params).forEach(([k, v]) => {
      if (v) search.set(k, v);
    });
    return request(`/submissions?${search.toString()}`);
  },

  analyzeSubmission: (payload) =>
    request("/submissions/analyze", {
      method: "POST",
      body: JSON.stringify(payload),
    }),

  reanalyzeSubmission: (id) =>
    request(`/submissions/${id}/reanalyze`, {
      method: "POST",
    }),

  deleteSubmission: (id) =>
    request(`/submissions/${id}`, {
      method: "DELETE",
    }),

  getPracticePlan: (studentId = 1) => request(`/practice-plan?studentId=${studentId}`),

  generatePracticePlan: (studentId = 1) =>
    request(`/practice-plan/generate?studentId=${studentId}`, {
      method: "POST",
    }),

  updatePlanItemStatus: (itemId, status) =>
    request(`/practice-plan/items/${itemId}`, {
      method: "PATCH",
      body: JSON.stringify({ status }),
    }),
};
