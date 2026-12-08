from dataclasses import dataclass


@dataclass
class ProviderOutput:
    summary: str
    findings: list[str]
    recommended_actions: list[str]


class ProviderRouter:
    """Simple provider router for educational clarity."""

    def run(self, provider: str, prompt: str) -> ProviderOutput:
        provider_name = provider.lower()

        if provider_name == "anthropic":
            return ProviderOutput(
                summary=f"Anthropic analysis for: {prompt}",
                findings=["Simulated provider output for MVP foundation"],
                recommended_actions=["Wire real Anthropic SDK call in Phase 4"],
            )

        if provider_name == "ollama":
            return ProviderOutput(
                summary=f"Ollama local analysis for: {prompt}",
                findings=["Local provider route selected"],
                recommended_actions=["Ensure ollama model is available locally"],
            )

        return ProviderOutput(
            summary=f"OpenAI analysis for: {prompt}",
            findings=["Simulated provider output for MVP foundation"],
            recommended_actions=["Wire real OpenAI SDK call in Phase 4"],
        )
