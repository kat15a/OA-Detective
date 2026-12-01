from __future__ import annotations

import os
from flask import Flask, jsonify, request

from analyzer.service import analyze_submission

app = Flask(__name__)


@app.get("/health")
def health():
    llm_configured = bool(os.getenv("OPENAI_API_KEY") or os.getenv("GEMINI_API_KEY"))
    return jsonify(
        {
            "status": "UP",
            "service": "oa-detective-python-analyzer",
            "llmConfigured": llm_configured,
        }
    )


@app.post("/analyze")
def analyze():
    payload = request.get_json(silent=True) or {}
    code = payload.get("submitted_code")
    if not code or not str(code).strip():
        return jsonify({"error": "submitted_code is required"}), 400
    result = analyze_submission(payload)
    return jsonify(result), 200


if __name__ == "__main__":
    port = int(os.getenv("ANALYZER_PORT", "5001"))
    app.run(host="0.0.0.0", port=port)
