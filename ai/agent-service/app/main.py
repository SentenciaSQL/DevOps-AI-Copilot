import json
from collections.abc import Iterator

from fastapi import FastAPI
from fastapi.responses import StreamingResponse

from app.config import config
from app.models.schemas import AiExecuteRequest, AiExecuteResponse
from app.services.mcp_client import invoke_tools, list_mcp_servers
from app.services.providers import ProviderRouter
from app.workflows.rca_workflow import run_rca
from app.workflows.simple_devops_workflow import build_workflow

app = FastAPI(title=config.app_name)
workflow = build_workflow()


@app.get("/health")
def health():
    return {"status": "UP", "service": config.app_name}


@app.get("/v1/mcp/servers")
def mcp_servers_proxy():
    """Educational helper: list MCP servers from the Java backend."""

    return {"servers": list_mcp_servers()}


@app.post("/v1/ai/execute", response_model=AiExecuteResponse)
def execute_ai(request: AiExecuteRequest):
    provider = request.provider or config.default_provider

    result = workflow.invoke(
        {
            "prompt": request.userPrompt,
            "provider": provider,
            "tools": request.availableTools,
            "mcp_server_id": request.mcpServerId,
            "tool_arguments": request.toolArguments,
            "provider_summary": "",
            "findings": [],
            "actions": [],
            "tool_calls": [],
            "provider_mode": "FALLBACK",
        }
    )

    tool_calls = result["tool_calls"]
    requires_approval = any(
        isinstance(call, dict) and str(call.get("status", "")).upper() == "DENIED"
        for call in tool_calls
    )

    return AiExecuteResponse(
        requestId=request.requestId,
        status="COMPLETED",
        summary=result["provider_summary"],
        findings=result["findings"],
        recommendedActions=result["actions"],
        toolCalls=tool_calls,
        requiresApproval=requires_approval,
    )


@app.post("/v1/ai/execute/stream")
def execute_ai_stream(request: AiExecuteRequest):
    """SSE stream of AI execution progress for the Java backend / UI."""

    def event_stream() -> Iterator[str]:
        provider = request.provider or config.default_provider
        yield _sse("started", {
            "requestId": request.requestId,
            "provider": provider,
            "message": "AI execution started",
        })

        yield _sse("analyzing", {
            "requestId": request.requestId,
            "message": f"Analyzing request with provider '{provider}'",
        })

        router = ProviderRouter()
        analysis = router.run(provider, request.userPrompt)
        yield _sse("analysis_completed", {
            "requestId": request.requestId,
            "summary": analysis.summary,
            "findings": analysis.findings,
            "recommendedActions": analysis.recommended_actions,
            "providerMode": analysis.mode,
        })

        tool_calls = []
        for tool_name in request.availableTools[:5]:
            yield _sse("tool_started", {
                "requestId": request.requestId,
                "toolName": tool_name,
                "message": f"Invoking tool {tool_name}",
            })
            results = invoke_tools(
                tool_names=[tool_name],
                mcp_server_id=request.mcpServerId,
                arguments=request.toolArguments,
            )
            call = results[0] if results else None
            if call is not None:
                tool_calls.append(call.model_dump())
                yield _sse("tool_finished", {
                    "requestId": request.requestId,
                    "toolName": call.toolName,
                    "status": call.status,
                    "durationMs": call.durationMs,
                    "output": call.output,
                })

        requires_approval = any(
            str(call.get("status", "")).upper() == "DENIED" for call in tool_calls
        )
        findings = list(analysis.findings)
        if analysis.mode == "FALLBACK":
            findings.append("LLM provider used fallback mode (missing credentials or provider error).")
        if any(str(call.get("status", "")).upper() == "SIMULATED" for call in tool_calls):
            findings.append("One or more tool calls were simulated because no mcpServerId was provided.")

        prompt_tokens = max(1, len(request.userPrompt) // 4)
        completion_tokens = max(1, len(analysis.summary) // 4)
        estimated_cost = round((prompt_tokens + completion_tokens) * 0.0000005, 6)

        final_payload = {
            "requestId": request.requestId,
            "status": "COMPLETED",
            "summary": analysis.summary,
            "findings": findings,
            "recommendedActions": analysis.recommended_actions,
            "toolCalls": tool_calls,
            "requiresApproval": requires_approval,
            "providerMode": analysis.mode,
            "promptTokens": prompt_tokens,
            "completionTokens": completion_tokens,
            "estimatedCostUsd": estimated_cost,
        }
        yield _sse("completed", final_payload)

    return StreamingResponse(event_stream(), media_type="text/event-stream")


@app.post("/v1/ai/rca")
def execute_rca(payload: dict):
    """RCA enrichment endpoint used by the Java backend.

    Output is hypothesis-oriented. Java decides confirmed findings from evidence.
    """

    return run_rca(
        incident_summary=str(payload.get("incidentSummary") or ""),
        affected_service=payload.get("affectedService"),
        logs_evidence=payload.get("logsEvidence"),
        deployment_evidence=payload.get("deploymentEvidence"),
        metrics_evidence=payload.get("metricsEvidence"),
        provider=str(payload.get("provider") or config.default_provider),
    )


def _sse(event_type: str, payload: dict) -> str:
    body = json.dumps({"type": event_type, **payload})
    return f"event: {event_type}\ndata: {body}\n\n"
