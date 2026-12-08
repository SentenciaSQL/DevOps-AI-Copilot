import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MockPlatformService } from '../../core/services/mock-platform.service';
import { WorkspaceStateService } from '../../core/state/workspace-state.service';
import {
  CopilotMessage,
  CopilotProposedAction,
} from '../../core/models/platform.models';
import { PageHeaderComponent } from '../../shared/components/page-header.component';
import { StatusBadgeComponent } from '../../shared/components/status-badge.component';
import { LogViewerComponent } from '../../shared/components/log-viewer.component';

@Component({
  selector: 'app-ai-copilot-page',
  standalone: true,
  imports: [FormsModule, PageHeaderComponent, StatusBadgeComponent, LogViewerComponent],
  template: `
    <app-page-header
      title="AI Copilot"
      subtitle="Ask questions about deployments, pipelines, infrastructure, and incidents."
    >
      <span class="chip">Provider · {{ workspace.preferences().defaultProvider }}</span>
      <span class="chip">Data · simulated Phase 2</span>
    </app-page-header>

    <section class="copilot-layout">
      <article class="card chat-panel">
        <div class="suggestions">
          @for (prompt of suggestedPrompts; track prompt) {
            <button class="btn" type="button" (click)="ask(prompt)">{{ prompt }}</button>
          }
        </div>

        <div class="messages">
          @for (message of messages(); track message.id) {
            <div class="message" [attr.data-role]="message.role">
              <div class="message-meta">
                <strong>{{ message.role === 'user' ? 'You' : 'Copilot' }}</strong>
                <span class="muted">{{ message.timestamp }}</span>
              </div>
              <p class="message-body">{{ message.content }}</p>

              @if (message.tools?.length) {
                <div class="tools">
                  <div class="section-label">Tools used</div>
                  @for (tool of message.tools; track tool.name) {
                    <div class="tool-row">
                      <span>{{ tool.name }}</span>
                      <app-status-badge [label]="tool.status" [tone]="tool.status === 'success' ? 'ok' : tool.status === 'running' ? 'warn' : 'danger'" />
                      @if (tool.durationMs) {
                        <span class="muted tiny">{{ tool.durationMs }}ms</span>
                      }
                    </div>
                  }
                </div>
              }

              @if (message.recommendations?.length) {
                <div class="recs">
                  <div class="section-label">Recommendations</div>
                  <ul>
                    @for (rec of message.recommendations; track rec) {
                      <li>{{ rec }}</li>
                    }
                  </ul>
                </div>
              }

              @if (message.proposedActions?.length) {
                <div class="actions">
                  <div class="section-label">Proposed actions · approval required</div>
                  @for (action of message.proposedActions; track action.id) {
                    <div class="action-row">
                      <div>
                        <div class="row-title">{{ action.label }}</div>
                        <app-status-badge [label]="action.riskLevel + ' risk'" [tone]="action.riskLevel" />
                      </div>
                      <div class="action-buttons">
                        @if (action.approvalStatus === 'pending') {
                          <button class="btn btn-ok" type="button" (click)="decide(message.id, action.id, 'approved')">Approve</button>
                          <button class="btn btn-danger" type="button" (click)="decide(message.id, action.id, 'rejected')">Reject</button>
                        } @else {
                          <app-status-badge [label]="action.approvalStatus" [tone]="action.approvalStatus === 'approved' ? 'ok' : 'danger'" />
                        }
                      </div>
                    </div>
                  }
                </div>
              }

              @if (message.technicalDetails) {
                <button class="btn" type="button" (click)="toggleDetails(message.id)">
                  {{ message.expanded ? 'Hide technical details' : 'Show technical details' }}
                </button>
                @if (message.expanded) {
                  <app-log-viewer [content]="message.technicalDetails" title="Tool output" />
                }
              }
            </div>
          }
        </div>

        <form class="composer" (ngSubmit)="submit()">
          <input
            class="field"
            name="prompt"
            [(ngModel)]="draft"
            placeholder="Why did my latest deployment fail?"
            [disabled]="busy()"
          />
          <button class="btn btn-primary" type="submit" [disabled]="busy() || !draft.trim()">
            {{ busy() ? 'Working…' : 'Send' }}
          </button>
        </form>
      </article>

      <aside class="card side-panel">
        <h2 class="panel-title">Live execution</h2>
        <div class="stack">
          <div class="side-item">
            <div class="muted tiny">Status</div>
            <app-status-badge [label]="busy() ? 'running' : 'idle'" [tone]="busy() ? 'warn' : 'ok'" />
          </div>
          <div class="side-item">
            <div class="muted tiny">Environment</div>
            <div>{{ workspace.selectedEnvironment() }}</div>
          </div>
          <div class="side-item">
            <div class="muted tiny">Connected tools</div>
            <div class="chip-list">
              @for (integration of data.integrations(); track integration.id) {
                <span class="chip">{{ integration.kind }}</span>
              }
            </div>
          </div>
          <div class="side-item">
            <div class="muted tiny">Safety</div>
            <p class="muted tiny copy">
              Read-only tools can run automatically. Destructive production actions always require approval.
            </p>
          </div>
        </div>
      </aside>
    </section>
  `,
  styles: [
    `
      .copilot-layout {
        display: grid;
        grid-template-columns: minmax(0, 1fr) 280px;
        gap: 0.9rem;
      }

      .chat-panel,
      .side-panel {
        padding: 1rem;
      }

      .suggestions {
        display: flex;
        flex-wrap: wrap;
        gap: 0.45rem;
        margin-bottom: 0.9rem;
      }

      .messages {
        display: grid;
        gap: 0.75rem;
        max-height: 62vh;
        overflow: auto;
        padding-right: 0.2rem;
        margin-bottom: 0.9rem;
      }

      .message {
        border: 1px solid var(--border);
        border-radius: 14px;
        padding: 0.85rem;
        background: color-mix(in srgb, var(--bg-soft) 78%, transparent);
      }

      .message[data-role='user'] {
        background: color-mix(in srgb, var(--accent-soft) 70%, var(--bg-soft));
      }

      .message-meta {
        display: flex;
        justify-content: space-between;
        gap: 0.75rem;
        margin-bottom: 0.4rem;
        font-size: 0.78rem;
      }

      .message-body {
        margin: 0;
        line-height: 1.5;
        font-size: 0.92rem;
      }

      .section-label {
        margin: 0.75rem 0 0.4rem;
        font-size: 0.72rem;
        text-transform: uppercase;
        letter-spacing: 0.05em;
        color: var(--text-subtle);
        font-weight: 600;
      }

      .tools,
      .recs,
      .actions {
        margin-top: 0.35rem;
      }

      .tool-row,
      .action-row {
        display: flex;
        justify-content: space-between;
        gap: 0.75rem;
        align-items: center;
        padding: 0.45rem 0;
        border-bottom: 1px solid var(--border);
        font-size: 0.84rem;
      }

      .action-buttons {
        display: flex;
        gap: 0.4rem;
      }

      .recs ul {
        margin: 0;
        padding-left: 1.1rem;
        color: var(--text-subtle);
        font-size: 0.86rem;
      }

      .composer {
        display: flex;
        gap: 0.55rem;
      }

      .stack {
        display: grid;
        gap: 0.85rem;
      }

      .side-item {
        display: grid;
        gap: 0.3rem;
      }

      .chip-list {
        display: flex;
        flex-wrap: wrap;
        gap: 0.35rem;
      }

      .tiny {
        font-size: 0.74rem;
      }

      .copy {
        margin: 0;
        line-height: 1.45;
      }

      .row-title {
        font-weight: 600;
        margin-bottom: 0.25rem;
      }

      @media (max-width: 980px) {
        .copilot-layout {
          grid-template-columns: 1fr;
        }
      }
    `,
  ],
})
export class AiCopilotPageComponent {
  readonly data = inject(MockPlatformService);
  readonly workspace = inject(WorkspaceStateService);

  draft = '';
  busy = signal(false);

  suggestedPrompts = [
    'Why did my latest deployment fail?',
    'Show me unhealthy Kubernetes pods',
    'Analyze the latest Jenkins build',
    'Find errors in my application logs',
  ];

  messages = signal<CopilotMessage[]>([
    {
      id: 'm0',
      role: 'assistant',
      content:
        'I can inspect pipelines, deployments, logs, and incidents. Ask a question and I will summarize findings with clear next steps.',
      timestamp: 'just now',
    },
  ]);

  ask(prompt: string) {
    this.draft = prompt;
    this.submit();
  }

  submit() {
    const prompt = this.draft.trim();
    if (!prompt || this.busy()) {
      return;
    }

    const userMessage: CopilotMessage = {
      id: `u-${Date.now()}`,
      role: 'user',
      content: prompt,
      timestamp: 'now',
    };

    this.messages.update((items) => [...items, userMessage]);
    this.draft = '';
    this.busy.set(true);

    window.setTimeout(() => {
      this.messages.update((items) => [...items, this.buildAssistantReply(prompt)]);
      this.busy.set(false);
    }, 700);
  }

  toggleDetails(messageId: string) {
    this.messages.update((items) =>
      items.map((item) => (item.id === messageId ? { ...item, expanded: !item.expanded } : item)),
    );
  }

  decide(messageId: string, actionId: string, decision: CopilotProposedAction['approvalStatus']) {
    this.messages.update((items) =>
      items.map((item) => {
        if (item.id !== messageId || !item.proposedActions) {
          return item;
        }
        return {
          ...item,
          proposedActions: item.proposedActions.map((action) =>
            action.id === actionId ? { ...action, approvalStatus: decision } : action,
          ),
        };
      }),
    );
  }

  private buildAssistantReply(prompt: string): CopilotMessage {
    const lower = prompt.toLowerCase();
    const failedDeploy = lower.includes('deploy') || lower.includes('fail');
    const pods = lower.includes('pod') || lower.includes('kubernetes') || lower.includes('unhealthy');
    const jenkins = lower.includes('jenkins') || lower.includes('pipeline') || lower.includes('build');

    if (failedDeploy) {
      return {
        id: `a-${Date.now()}`,
        role: 'assistant',
        content:
          'The latest checkout-api deploy failed because ConfigMap checkout-config is missing STRIPE_WEBHOOK_SECRET. One pod is CrashLoopBackOff and error rate jumped after release 1.8.4.',
        timestamp: 'now',
        tools: [
          { name: 'jenkins.get_build', status: 'success', durationMs: 210 },
          { name: 'k8s.describe_pod', status: 'success', durationMs: 180 },
          { name: 'k8s.list_pods', status: 'success', durationMs: 140 },
        ],
        recommendations: [
          'Rollback checkout-api to 1.8.3',
          'Restore the missing secret and validate config before redeploy',
        ],
        proposedActions: [
          {
            id: 'act-1',
            label: 'Rollback checkout-api deployment in Production',
            riskLevel: 'high',
            approvalStatus: 'pending',
          },
        ],
        technicalDetails: `prompt: ${prompt}
tools:
- jenkins.get_build => FAILED stage Deploy
- k8s.describe_pod => CrashLoopBackOff (missing env STRIPE_WEBHOOK_SECRET)
- k8s.list_pods => checkout-api-7d8f9c unhealthy`,
      };
    }

    if (pods) {
      return {
        id: `a-${Date.now()}`,
        role: 'assistant',
        content:
          'I found 2 unhealthy workloads: checkout-api-7d8f9c (critical, 7 restarts) and prometheus-0 (degraded memory pressure on node ip-10-0-14-8).',
        timestamp: 'now',
        tools: [{ name: 'k8s.list_pods', status: 'success', durationMs: 160 }],
        recommendations: [
          'Inspect checkout-api events and recent deploy diff',
          'Consider temporary node scale-out while memory pressure is high',
        ],
        technicalDetails: `namespace=checkout pod=checkout-api-7d8f9c status=CrashLoopBackOff
namespace=monitoring pod=prometheus-0 status=degraded memory=1.2Gi`,
      };
    }

    if (jenkins) {
      return {
        id: `a-${Date.now()}`,
        role: 'assistant',
        content:
          'payments-ci #1842 succeeded, but the integration test stage was about 3 minutes slower than baseline. No deploy blocker detected.',
        timestamp: 'now',
        tools: [{ name: 'jenkins.get_build', status: 'success', durationMs: 190 }],
        recommendations: [
          'Review flaky order-flow tests',
          'Isolate CI database pool to reduce stage variance',
        ],
        technicalDetails: `build=payments-ci#1842 status=SUCCESS duration=8m12s
stage=Integration Tests duration=3m05s (+3m vs baseline)`,
      };
    }

    return {
      id: `a-${Date.now()}`,
      role: 'assistant',
      content:
        'I prepared a simulated investigation path for this request. In Phase 4 this will call the Python AI service and real MCP tools through the Java backend.',
      timestamp: 'now',
      tools: [
        { name: 'github.get_workflow_run', status: 'success', durationMs: 120 },
        { name: 'k8s.list_pods', status: 'success', durationMs: 150 },
      ],
      recommendations: ['Refine the question with a service name or time window'],
      technicalDetails: `Simulated response for prompt: ${prompt}`,
    };
  }
}
