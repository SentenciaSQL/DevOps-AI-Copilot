# User guide

Demo login after Compose start: `admin@devops.local` / `Admin123!`

## First-run path

1. Open **Onboarding**.
2. Create your first project.
3. Open **Marketplace**, then **MCP Integrations** to register GitHub / Jenkins / Kubernetes endpoints.
4. Use **Test connection** and **Discover tools**. Until a real MCP endpoint answers, tools stay `REFERENCE_CATALOG` (not fake LIVE).
5. Open **AI Copilot** and run a prompt. Risky MCP actions create **approvals** — nothing mutates without a human decision.
6. Optionally apply an **Automation template** (still approval-gated for `RUN_MCP_TOOL`).

## Core screens

| Screen | Purpose |
|--------|---------|
| Overview | Live aggregates where wired; remaining simulated cards are labeled |
| Onboarding | Guided launch checklist |
| AI Copilot | Provider-backed prompts with SSE timeline |
| Marketplace | Integration catalog + status |
| MCP Integrations | Register/test/discover/execute MCP servers |
| Automations | Rules, templates, runs |
| Analytics | 7-day product + operational summary |
| Organization | Members, invitations, plan usage |

## Safety rules operators should know

- LLM output never grants authorization.
- Mutating MCP tools require `OperationApproval`.
- Automations do not auto-remediate production changes.
