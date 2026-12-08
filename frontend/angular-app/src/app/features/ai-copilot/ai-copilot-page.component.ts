import { Component, OnDestroy, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { AiApiService } from '../../core/services/ai-api.service';
import { McpApiService } from '../../core/services/mcp-api.service';
import { WorkspaceStateService } from '../../core/state/workspace-state.service';
import {
  CopilotMessage,
  CopilotProposedAction,
  CopilotToolEvent,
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
      <span class="chip">{{ modeLabel() }}</span>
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
                      <app-status-badge
                        [label]="tool.status"
                        [tone]="tool.status === 'success' ? 'ok' : tool.status === 'running' ? 'warn' : 'danger'"
                      />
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
                  <app-log-viewer [content]="message.technicalDetails" title="Execution details" />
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
            <div class="muted tiny">Progress</div>
            <p class="muted tiny copy">{{ progress() }}</p>
          </div>
          <div class="side-item">
            <div class="muted tiny">Safety</div>
            <p class="muted tiny copy">
              Java owns authorization. Mutating MCP tools require explicit approval and are never auto-run by the AI service.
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
export class AiCopilotPageComponent implements OnDestroy {
  readonly workspace = inject(WorkspaceStateService);
  private readonly aiApi = inject(AiApiService);
  private readonly mcpApi = inject(McpApiService);

  draft = '';
  busy = signal(false);
  progress = signal('Idle');
  modeLabel = signal('Phase 4 · Java + Python streaming');
  private unsubscribeStream: (() => void) | null = null;
  private selectedMcpServerId: string | undefined;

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
        'I can inspect pipelines, deployments, logs, and incidents through the Java backend and Python AI service. Ask a question to start a live execution stream.',
      timestamp: 'just now',
    },
  ]);

  constructor() {
    this.mcpApi.listServers().subscribe((result) => {
      if (result.ok && result.servers.length) {
        this.selectedMcpServerId = result.servers[0].id;
      }
    });
  }

  ngOnDestroy() {
    this.unsubscribeStream?.();
  }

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
    const assistantId = `a-${Date.now()}`;
    const assistantMessage: CopilotMessage = {
      id: assistantId,
      role: 'assistant',
      content: 'Starting AI execution…',
      timestamp: 'now',
      tools: [],
      recommendations: [],
      proposedActions: [],
      technicalDetails: '',
    };

    this.messages.update((items) => [...items, userMessage, assistantMessage]);
    this.draft = '';
    this.busy.set(true);
    this.progress.set('Submitting to Java backend…');

    this.aiApi
      .start({
        prompt,
        provider: this.workspace.preferences().defaultProvider,
        environment: this.workspace.selectedEnvironment(),
        mcpServerId: this.selectedMcpServerId,
        availableTools: [],
      })
      .subscribe({
        next: (execution) => {
          this.modeLabel.set('Live · streaming via Java SSE');
          this.progress.set(`Execution ${execution.id} running…`);
          this.unsubscribeStream?.();
          this.unsubscribeStream = this.aiApi.stream(execution.id, (event) =>
            this.onStreamEvent(assistantId, event),
          );
        },
        error: () => {
          this.modeLabel.set('Fallback · backend unavailable');
          this.progress.set('Backend unavailable — local fallback response');
          this.patchMessage(assistantId, {
            content:
              'Java AI API is unavailable. Showing a local fallback response so the UI remains usable. Start the backend/AI services for live streaming.',
            recommendations: ['Run docker compose up --build', 'Verify /api/v1/ai/executions'],
            technicalDetails: 'Fallback mode: POST /api/v1/ai/executions failed',
          });
          this.busy.set(false);
        },
      });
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

  private onStreamEvent(messageId: string, event: Record<string, unknown>) {
    const type = String(event['type'] || 'message');
    this.progress.set(`${type}: ${String(event['message'] || event['summary'] || '')}`.trim());

    if (type === 'analysis_completed') {
      this.patchMessage(messageId, {
        content: String(event['summary'] || 'Analysis completed'),
        recommendations: Array.isArray(event['recommendedActions'])
          ? (event['recommendedActions'] as string[])
          : [],
      });
    }

    if (type === 'tool_started') {
      const toolName = String(event['toolName'] || 'tool');
      this.updateTool(messageId, {
        name: toolName,
        status: 'running',
      });
    }

    if (type === 'tool_finished') {
      const toolName = String(event['toolName'] || 'tool');
      const status = String(event['status'] || 'success').toLowerCase();
      this.updateTool(messageId, {
        name: toolName,
        status: status === 'success' ? 'success' : status === 'simulated' ? 'running' : 'failed',
        durationMs: Number(event['durationMs'] || 0),
      });
      if (String(event['status']).toUpperCase() === 'DENIED') {
        this.appendProposedAction(messageId, {
          id: `approval-${toolName}-${Date.now()}`,
          label: `Approve mutating tool ${toolName}`,
          riskLevel: 'high',
          approvalStatus: 'pending',
        });
      }
    }

    if (type === 'completed' || type === 'done' || type === 'persisted') {
      const findings = Array.isArray(event['findings']) ? (event['findings'] as string[]) : [];
      const recommendations = Array.isArray(event['recommendedActions'])
        ? (event['recommendedActions'] as string[])
        : undefined;
      this.patchMessage(messageId, {
        content: String(event['summary'] || this.findMessage(messageId)?.content || 'Completed'),
        recommendations: recommendations || this.findMessage(messageId)?.recommendations || [],
        technicalDetails: JSON.stringify({ findings, event }, null, 2),
      });
      if (type !== 'persisted') {
        // keep streaming until persisted/done
      }
      if (type === 'done' || type === 'persisted' || type === 'completed') {
        this.busy.set(false);
        this.progress.set('Completed');
        this.unsubscribeStream?.();
        this.unsubscribeStream = null;
      }
    }

    if (type === 'failed' || type === 'stream_error' || type === 'timeout') {
      this.patchMessage(messageId, {
        content: `Execution failed: ${String(event['message'] || type)}`,
        technicalDetails: JSON.stringify(event, null, 2),
      });
      this.busy.set(false);
      this.progress.set('Failed');
      this.unsubscribeStream?.();
      this.unsubscribeStream = null;
    }
  }

  private findMessage(id: string) {
    return this.messages().find((item) => item.id === id);
  }

  private patchMessage(id: string, patch: Partial<CopilotMessage>) {
    this.messages.update((items) => items.map((item) => (item.id === id ? { ...item, ...patch } : item)));
  }

  private updateTool(messageId: string, tool: CopilotToolEvent) {
    this.messages.update((items) =>
      items.map((item) => {
        if (item.id !== messageId) {
          return item;
        }
        const tools = [...(item.tools || [])];
        const index = tools.findIndex((entry) => entry.name === tool.name);
        if (index >= 0) {
          tools[index] = { ...tools[index], ...tool };
        } else {
          tools.push(tool);
        }
        return { ...item, tools };
      }),
    );
  }

  private appendProposedAction(messageId: string, action: CopilotProposedAction) {
    this.messages.update((items) =>
      items.map((item) => {
        if (item.id !== messageId) {
          return item;
        }
        return {
          ...item,
          proposedActions: [...(item.proposedActions || []), action],
        };
      }),
    );
  }
}
