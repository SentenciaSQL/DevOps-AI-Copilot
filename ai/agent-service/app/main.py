from fastapi import FastAPI
from app.config import config
from app.models.schemas import AiExecuteRequest, AiExecuteResponse
from app.workflows.simple_devops_workflow import build_workflow

app = FastAPI(title=config.app_name)
workflow = build_workflow()


@app.get("/health")
def health():
    return {"status": "UP", "service": config.app_name}


@app.post("/v1/ai/execute", response_model=AiExecuteResponse)
def execute_ai(request: AiExecuteRequest):
    provider = request.provider or config.default_provider

    result = workflow.invoke(
        {
            "prompt": request.userPrompt,
            "provider": provider,
            "tools": request.availableTools,
            "provider_summary": "",
            "findings": [],
            "actions": [],
            "tool_calls": [],
        }
    )

    return AiExecuteResponse(
        requestId=request.requestId,
        status="COMPLETED",
        summary=result["provider_summary"],
        findings=result["findings"],
        recommendedActions=result["actions"],
        toolCalls=result["tool_calls"],
        requiresApproval=False,
    )
