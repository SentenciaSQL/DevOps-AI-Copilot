from pydantic import BaseModel
import os


class AppConfig(BaseModel):
    app_name: str = "devops-ai-copilot-agent-service"
    default_provider: str = os.getenv("AI_DEFAULT_PROVIDER", "openai")
    openai_api_key: str | None = os.getenv("OPENAI_API_KEY")
    anthropic_api_key: str | None = os.getenv("ANTHROPIC_API_KEY")
    ollama_base_url: str = os.getenv("OLLAMA_BASE_URL", "http://ollama:11434")
    # Java backend owns MCP authorization and execution.
    java_backend_url: str = os.getenv("JAVA_BACKEND_URL", "http://backend:8080")
    internal_token: str = os.getenv("DEVOPS_INTERNAL_TOKEN", "dev-internal-token-change-me")


config = AppConfig()
