from pydantic import BaseModel, Field
from typing import Any


class AiExecuteRequest(BaseModel):
    requestId: str
    projectId: str
    environment: str
    userPrompt: str
    availableTools: list[str] = Field(default_factory=list)
    provider: str | None = None
    # Optional MCP server id managed by the Java backend.
    mcpServerId: str | None = None
    toolArguments: dict[str, Any] = Field(default_factory=dict)


class ToolCallResult(BaseModel):
    toolName: str
    status: str
    durationMs: int
    output: dict[str, Any] | None = None


class AiExecuteResponse(BaseModel):
    requestId: str
    status: str
    summary: str
    findings: list[str]
    recommendedActions: list[str]
    toolCalls: list[ToolCallResult]
    requiresApproval: bool
