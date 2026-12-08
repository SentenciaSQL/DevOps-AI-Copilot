import time
from app.models.schemas import ToolCallResult


def invoke_tools(tool_names: list[str]) -> list[ToolCallResult]:
    """Phase 1 simulated MCP invocation hook.

    Real MCP server sessions and tool execution wiring will be added in Phase 3.
    """

    results: list[ToolCallResult] = []
    for tool in tool_names[:3]:
        start = time.time()
        time.sleep(0.03)
        elapsed = int((time.time() - start) * 1000)
        results.append(
            ToolCallResult(
                toolName=tool,
                status="SUCCESS",
                durationMs=elapsed,
                output={"note": "Simulated MCP output in Phase 1"},
            )
        )
    return results
