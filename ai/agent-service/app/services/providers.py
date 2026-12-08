"""LLM provider router.

Educational and intentionally simple:
- Prefer real SDK calls when API keys / endpoints are configured.
- Fall back to an explicit offline analysis when credentials are missing.
- Never pretend a live provider call succeeded if it did not.
"""

from __future__ import annotations

from dataclasses import dataclass
import json

from app.config import config


@dataclass
class ProviderOutput:
    summary: str
    findings: list[str]
    recommended_actions: list[str]
    mode: str  # LIVE or FALLBACK


SYSTEM_PROMPT = """You are DevOps AI Copilot.
Analyze the user's DevOps question and return STRICT JSON with keys:
summary (string), findings (array of strings), recommendedActions (array of strings).
Keep the summary understandable for engineers. Do not invent live infrastructure facts.
If evidence is missing, say what should be inspected next.
"""


class ProviderRouter:
    def run(self, provider: str, prompt: str) -> ProviderOutput:
        name = (provider or "openai").lower()

        if name == "anthropic":
            return self._run_anthropic(prompt)
        if name == "ollama":
            return self._run_ollama(prompt)
        return self._run_openai(prompt)

    def _run_openai(self, prompt: str) -> ProviderOutput:
        if not config.openai_api_key:
            return self._fallback("openai", prompt, "OPENAI_API_KEY is not configured")

        try:
            from openai import OpenAI

            client = OpenAI(api_key=config.openai_api_key)
            response = client.chat.completions.create(
                model="gpt-4o-mini",
                temperature=0.2,
                response_format={"type": "json_object"},
                messages=[
                    {"role": "system", "content": SYSTEM_PROMPT},
                    {"role": "user", "content": prompt},
                ],
            )
            content = response.choices[0].message.content or "{}"
            return self._parse_json(content, mode="LIVE")
        except Exception as exc:  # noqa: BLE001
            return self._fallback("openai", prompt, f"OpenAI call failed: {exc}")

    def _run_anthropic(self, prompt: str) -> ProviderOutput:
        if not config.anthropic_api_key:
            return self._fallback("anthropic", prompt, "ANTHROPIC_API_KEY is not configured")

        try:
            from anthropic import Anthropic

            client = Anthropic(api_key=config.anthropic_api_key)
            message = client.messages.create(
                model="claude-3-5-haiku-latest",
                max_tokens=800,
                temperature=0.2,
                system=SYSTEM_PROMPT,
                messages=[{"role": "user", "content": prompt}],
            )
            content = "".join(block.text for block in message.content if hasattr(block, "text"))
            return self._parse_json(content, mode="LIVE")
        except Exception as exc:  # noqa: BLE001
            return self._fallback("anthropic", prompt, f"Anthropic call failed: {exc}")

    def _run_ollama(self, prompt: str) -> ProviderOutput:
        import httpx

        url = f"{config.ollama_base_url.rstrip('/')}/api/chat"
        payload = {
            "model": "llama3.2",
            "stream": False,
            "format": "json",
            "messages": [
                {"role": "system", "content": SYSTEM_PROMPT},
                {"role": "user", "content": prompt},
            ],
        }
        try:
            response = httpx.post(url, json=payload, timeout=30.0)
            response.raise_for_status()
            content = response.json().get("message", {}).get("content", "{}")
            return self._parse_json(content, mode="LIVE")
        except Exception as exc:  # noqa: BLE001
            return self._fallback("ollama", prompt, f"Ollama call failed: {exc}")

    def _parse_json(self, content: str, mode: str) -> ProviderOutput:
        try:
            start = content.find("{")
            end = content.rfind("}")
            raw = content[start : end + 1] if start >= 0 and end >= start else content
            data = json.loads(raw)
            return ProviderOutput(
                summary=str(data.get("summary") or "Analysis completed"),
                findings=[str(item) for item in data.get("findings", [])],
                recommended_actions=[str(item) for item in data.get("recommendedActions", [])],
                mode=mode,
            )
        except Exception:  # noqa: BLE001
            return ProviderOutput(
                summary=content.strip()[:1000] or "Provider returned an unparsable response",
                findings=["Provider response was not valid JSON; showing raw summary"],
                recommended_actions=["Retry with a narrower question"],
                mode=mode,
            )

    def _fallback(self, provider: str, prompt: str, reason: str) -> ProviderOutput:
        lower = prompt.lower()
        if "deploy" in lower or "fail" in lower:
            findings = [
                "Check the latest deploy logs and ConfigMap/Secret diffs",
                "Inspect CrashLoopBackOff pods related to the release",
            ]
            actions = [
                "Compare the failed revision with the last healthy release",
                "Validate required environment variables before redeploy",
            ]
            summary = (
                "Deployment-failure analysis path selected. "
                f"Live {provider} call unavailable ({reason})."
            )
        elif "pod" in lower or "kubernetes" in lower:
            findings = [
                "Look for pods with CrashLoopBackOff or high restart counts",
                "Check node pressure if multiple workloads are unhealthy",
            ]
            actions = [
                "Describe the unhealthy pods and recent events",
                "Review resource requests/limits on the affected workloads",
            ]
            summary = (
                "Kubernetes health analysis path selected. "
                f"Live {provider} call unavailable ({reason})."
            )
        elif "jenkins" in lower or "pipeline" in lower or "build" in lower:
            findings = [
                "Inspect the failed or slow stage in the latest build",
                "Compare stage duration against the recent baseline",
            ]
            actions = [
                "Open the failing stage logs",
                "Quarantine flaky tests if the failure is non-deterministic",
            ]
            summary = (
                "Pipeline analysis path selected. "
                f"Live {provider} call unavailable ({reason})."
            )
        else:
            findings = [
                "Identify the affected service, environment, and time window",
                "Gather related pipeline, deployment, and log evidence",
            ]
            actions = [
                "Ask a more specific follow-up with service/environment context",
            ]
            summary = (
                f"Offline provider fallback for {provider}. Reason: {reason}."
            )

        return ProviderOutput(
            summary=summary,
            findings=findings,
            recommended_actions=actions,
            mode="FALLBACK",
        )
