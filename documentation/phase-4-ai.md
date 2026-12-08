# Phase 4 — AI Integration

## Goal

Connect the Python AI service to LLM providers, keep a simple LangGraph workflow, route MCP tool calls through Java, and stream execution progress to the UI.

## Flow

1. Angular `POST /api/v1/ai/executions`
2. Java persists `AiExecution` and calls Python `/v1/ai/execute/stream`
3. Python emits SSE events: analyzing → tools → completed
4. Java stores `AiExecutionEvent` rows and exposes `GET /api/v1/ai/executions/{id}/stream`
5. Angular Copilot consumes the Java SSE stream

## Providers

- OpenAI (`OPENAI_API_KEY`)
- Anthropic (`ANTHROPIC_API_KEY`)
- Ollama (`OLLAMA_BASE_URL`)

If credentials/endpoints are missing, the provider returns an explicit **FALLBACK** analysis. It does not claim a live model call succeeded.

## Authorization

- MCP tools still execute only through Java.
- Mutating tools require approval (`approveMutating=true`).
- Denied mutating calls create `OperationApproval` records.
