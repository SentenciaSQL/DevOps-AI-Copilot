from typing import Any, TypedDict

from langgraph.graph import END, START, StateGraph

from app.services.mcp_client import invoke_tools
from app.services.providers import ProviderRouter


class WorkflowState(TypedDict):
    prompt: str
    provider: str
    tools: list[str]
    mcp_server_id: str | None
    tool_arguments: dict[str, Any]
    provider_summary: str
    findings: list[str]
    actions: list[str]
    tool_calls: list[dict]
    provider_mode: str


def analyze_request(state: WorkflowState) -> WorkflowState:
    """Step 1: ask the selected provider for a first-pass analysis."""

    router = ProviderRouter()
    output = router.run(state["provider"], state["prompt"])
    state["provider_summary"] = output.summary
    state["findings"] = list(output.findings)
    state["actions"] = list(output.recommended_actions)
    state["provider_mode"] = output.mode
    if output.mode == "FALLBACK":
        state["findings"] = [
            *state["findings"],
            "LLM provider used fallback mode (missing credentials or provider error).",
        ]
    return state


def run_tools(state: WorkflowState) -> WorkflowState:
    """Step 2: invoke MCP tools through Java (authorized path)."""

    tool_calls = invoke_tools(
        tool_names=state["tools"],
        mcp_server_id=state.get("mcp_server_id"),
        arguments=state.get("tool_arguments") or {},
    )
    state["tool_calls"] = [call.model_dump() for call in tool_calls]

    live_failures = [
        call for call in tool_calls if call.status in {"FAILED", "DENIED", "TIMEOUT"}
    ]
    simulated = [call for call in tool_calls if call.status == "SIMULATED"]

    if live_failures:
        state["findings"] = [
            *state["findings"],
            f"{len(live_failures)} MCP tool call(s) failed or were denied by Java authorization.",
        ]
    if simulated:
        state["findings"] = [
            *state["findings"],
            "One or more tool calls were simulated because no mcpServerId was provided.",
        ]

    return state


def build_workflow():
    graph = StateGraph(WorkflowState)
    graph.add_node("analyze_request", analyze_request)
    graph.add_node("run_tools", run_tools)
    graph.add_edge(START, "analyze_request")
    graph.add_edge("analyze_request", "run_tools")
    graph.add_edge("run_tools", END)
    return graph.compile()
