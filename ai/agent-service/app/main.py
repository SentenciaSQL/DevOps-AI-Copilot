from fastapi import FastAPI

from app.config import config
from app.models.schemas import AiExecuteRequest, AiExecuteResponse
from app.services.mcp_client import list_mcp_servers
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
        }
    )

    tool_calls = result["tool_calls"]
    requires_approval = any(
        isinstance(call, dict)
        and str(call.get("status", "")).upper() == "DENIED"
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
