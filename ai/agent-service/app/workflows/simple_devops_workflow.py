from typing import TypedDict
from langgraph.graph import StateGraph, START, END
from app.services.providers import ProviderRouter
from app.services.mcp_client import invoke_tools


class WorkflowState(TypedDict):
    prompt: str
    provider: str
    tools: list[str]
    provider_summary: str
    findings: list[str]
    actions: list[str]
    tool_calls: list[dict]


def analyze_request(state: WorkflowState) -> WorkflowState:
    router = ProviderRouter()
    output = router.run(state["provider"], state["prompt"])
    state["provider_summary"] = output.summary
    state["findings"] = output.findings
    state["actions"] = output.recommended_actions
    return state


def run_tools(state: WorkflowState) -> WorkflowState:
    tool_calls = invoke_tools(state["tools"])
    state["tool_calls"] = [call.model_dump() for call in tool_calls]
    return state


def build_workflow():
    graph = StateGraph(WorkflowState)
    graph.add_node("analyze_request", analyze_request)
    graph.add_node("run_tools", run_tools)
    graph.add_edge(START, "analyze_request")
    graph.add_edge("analyze_request", "run_tools")
    graph.add_edge("run_tools", END)
    return graph.compile()
