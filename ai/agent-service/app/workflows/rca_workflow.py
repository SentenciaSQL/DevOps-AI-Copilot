"""Simple RCA enrichment workflow (educational).

Returns hypotheses and recommendations. Confirmed findings remain Java-owned
based on operator-provided evidence — this module must not invent live infra facts.
"""

from __future__ import annotations

from app.services.providers import ProviderRouter


def run_rca(
    *,
    incident_summary: str,
    affected_service: str | None,
    logs_evidence: str | None,
    deployment_evidence: str | None,
    metrics_evidence: str | None,
    provider: str,
) -> dict:
    prompt = f"""
Perform root-cause analysis using ONLY the evidence below.
Do not invent infrastructure state that is not present in the evidence.
Clearly phrase uncertain items as hypotheses.

Incident: {incident_summary}
Affected service: {affected_service or 'unknown'}
Logs evidence: {logs_evidence or 'none'}
Deployment evidence: {deployment_evidence or 'none'}
Metrics evidence: {metrics_evidence or 'none'}

Return JSON keys summary, findings, recommendedActions.
"""
    analysis = ProviderRouter().run(provider, prompt)
    # Estimate naive token usage for cost tracking demos.
    prompt_tokens = max(1, len(prompt) // 4)
    completion_tokens = max(1, len(analysis.summary) // 4)
    estimated_cost = round((prompt_tokens + completion_tokens) * 0.0000005, 6)

    hypotheses = [f"{item}" for item in analysis.findings]
    if analysis.mode == "FALLBACK":
        hypotheses.append("Provider used FALLBACK mode — treat all AI statements as unverified hypotheses.")

    return {
        "summary": analysis.summary,
        "hypotheses": hypotheses,
        "recommendations": analysis.recommended_actions,
        "providerMode": analysis.mode,
        "promptTokens": prompt_tokens,
        "completionTokens": completion_tokens,
        "estimatedCostUsd": estimated_cost,
    }
