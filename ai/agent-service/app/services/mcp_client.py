"""MCP tool invocation helpers for the AI service.

IMPORTANT:
- The Java backend owns authorization, allowlisting, and audit history.
- This module either:
  1) calls Java MCP execution APIs (preferred), or
  2) returns an explicitly simulated result when no live server/tool is provided.

Keep this file simple and educational.
"""

from __future__ import annotations

import time
from typing import Any

import httpx

from app.config import config
from app.models.schemas import ToolCallResult


def _internal_headers() -> dict[str, str]:
    token = getattr(config, "internal_token", "") or ""
    return {"X-Internal-Token": token} if token else {}


def invoke_tools(
    tool_names: list[str],
    mcp_server_id: str | None = None,
    arguments: dict[str, Any] | None = None,
) -> list[ToolCallResult]:
    """Invoke MCP tools through the Java backend when possible."""

    if not tool_names:
        return []

    if mcp_server_id:
        return [_invoke_via_java(mcp_server_id, tool_name, arguments or {}) for tool_name in tool_names[:5]]

    # No server id means we cannot perform a real authorized MCP call.
    return [_simulated_result(tool_name) for tool_name in tool_names[:3]]


def list_mcp_servers() -> list[dict[str, Any]]:
    """Fetch registered MCP servers from Java."""

    url = f"{config.java_backend_url.rstrip('/')}/api/v1/mcp/servers"
    try:
        response = httpx.get(url, headers=_internal_headers(), timeout=8.0)
        response.raise_for_status()
        data = response.json()
        return data if isinstance(data, list) else []
    except Exception as exc:  # noqa: BLE001 - keep educational and explicit
        return [{"error": f"Unable to list MCP servers from Java: {exc}"}]


def _invoke_via_java(server_id: str, tool_name: str, arguments: dict[str, Any]) -> ToolCallResult:
    started = time.time()
    url = (
        f"{config.java_backend_url.rstrip('/')}"
        f"/api/v1/mcp/servers/{server_id}/tools/{tool_name}/execute"
    )
    payload = {
        "arguments": arguments,
        # AI service never auto-approves mutating tools.
        "approveMutating": False,
    }

    try:
        response = httpx.post(url, json=payload, headers=_internal_headers(), timeout=25.0)
        elapsed = int((time.time() - started) * 1000)
        body = response.json() if response.content else {}

        if response.status_code >= 400:
            return ToolCallResult(
                toolName=tool_name,
                status="FAILED",
                durationMs=elapsed,
                output={
                    "source": "JAVA_MCP_API",
                    "error": body if body else response.text,
                },
            )

        status = str(body.get("status", "FAILED"))
        return ToolCallResult(
            toolName=tool_name,
            status=status,
            durationMs=int(body.get("durationMs", elapsed)),
            output={
                "source": "JAVA_MCP_API",
                "responseJson": body.get("responseJson"),
                "errorMessage": body.get("errorMessage"),
                "executionId": body.get("executionId"),
                "readOnly": body.get("readOnly"),
            },
        )
    except Exception as exc:  # noqa: BLE001
        elapsed = int((time.time() - started) * 1000)
        return ToolCallResult(
            toolName=tool_name,
            status="FAILED",
            durationMs=elapsed,
            output={
                "source": "JAVA_MCP_API",
                "error": str(exc),
            },
        )


def _simulated_result(tool_name: str) -> ToolCallResult:
    started = time.time()
    time.sleep(0.02)
    elapsed = int((time.time() - started) * 1000)
    return ToolCallResult(
        toolName=tool_name,
        status="SIMULATED",
        durationMs=elapsed,
        output={
            "source": "SIMULATED",
            "note": (
                "No mcpServerId was provided. "
                "This is not a live MCP call. "
                "Pass mcpServerId to execute through the Java backend."
            ),
        },
    )
