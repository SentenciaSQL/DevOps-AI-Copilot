import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { AiApiService, AiExecutionResponse } from '../../core/services/ai-api.service';
import { McpApiService, McpExecutionApiModel } from '../../core/services/mcp-api.service';
import {
  ApprovalResponse,
  IntelligenceApiService,
} from '../../core/services/intelligence-api.service';
import { PageHeaderComponent } from '../../shared/components/page-header.component';
import { StatusBadgeComponent } from '../../shared/components/status-badge.component';

@Component({
  selector: 'app-execution-history-page',
  standalone: true,
  imports: [PageHeaderComponent, StatusBadgeComponent],
  template: `
    <app-page-header
      title="Execution History"
      subtitle="Audit MCP tool runs, AI executions, and human approvals."
    >
      <span class="chip">{{ sourceLabel() }}</span>
    </app-page-header>

    <section class="history-layout">
      <article class="card panel">
        <div class="tabs">
          <button class="btn" type="button" [class.btn-primary]="tab() === 'approvals'" (click)="tab.set('approvals')">
            Approvals
          </button>
          <button class="btn" type="button" [class.btn-primary]="tab() === 'ai'" (click)="tab.set('ai')">
            AI executions
          </button>
          <button class="btn" type="button" [class.btn-primary]="tab() === 'mcp'" (click)="tab.set('mcp')">
            MCP executions
          </button>
        </div>

        @if (tab() === 'approvals') {
          <table class="table">
            <thead>
              <tr>
                <th>Operation</th>
                <th>Risk</th>
                <th>Status</th>
                <th>Created</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              @for (item of approvals(); track item.id) {
                <tr>
                  <td>
                    <div class="row-title">{{ item.operationName }}</div>
                    <div class="muted tiny">{{ item.description }}</div>
                  </td>
                  <td><app-status-badge [label]="item.riskLevel" [tone]="item.riskLevel.toLowerCase()" /></td>
                  <td><app-status-badge [label]="item.status" [tone]="toneFor(item.status)" /></td>
                  <td>{{ item.createdAt }}</td>
                  <td class="actions">
                    @if (item.status === 'PENDING') {
                      <button class="btn btn-ok" type="button" (click)="approve(item.id)">Approve</button>
                      <button class="btn btn-danger" type="button" (click)="reject(item.id)">Reject</button>
                    }
                    @if (item.status === 'APPROVED') {
                      <button class="btn btn-primary" type="button" (click)="execute(item.id)">Execute</button>
                    }
                  </td>
                </tr>
              }
            </tbody>
          </table>
          @if (!approvals().length) {
            <p class="muted">No approval records yet. Investigate an incident or trigger a denied mutating MCP tool.</p>
          }
          @if (approvalMessage()) {
            <p class="muted">{{ approvalMessage() }}</p>
          }
        }

        @if (tab() === 'ai') {
          <table class="table">
            <thead>
              <tr>
                <th>Prompt</th>
                <th>Status</th>
                <th>Provider</th>
                <th>Started</th>
                <th>Approval</th>
              </tr>
            </thead>
            <tbody>
              @for (item of aiExecutions(); track item.id) {
                <tr class="clickable" (click)="selectedAiId.set(item.id)">
                  <td>{{ item.prompt }}</td>
                  <td><app-status-badge [label]="item.status" [tone]="toneFor(item.status)" /></td>
                  <td>{{ item.provider }}</td>
                  <td>{{ item.startedAt }}</td>
                  <td>{{ item.requiresApproval ? 'Required' : 'Not required' }}</td>
                </tr>
              }
            </tbody>
          </table>
          @if (!aiExecutions().length) {
            <p class="muted">No AI executions yet.</p>
          }
        }

        @if (tab() === 'mcp') {
          <table class="table">
            <thead>
              <tr>
                <th>Tool</th>
                <th>Status</th>
                <th>Duration</th>
                <th>Started</th>
                <th>Mode</th>
              </tr>
            </thead>
            <tbody>
              @for (item of mcpExecutions(); track item.id) {
                <tr class="clickable" (click)="selectedMcpId.set(item.id)">
                  <td>{{ item.toolName }}</td>
                  <td><app-status-badge [label]="item.status" [tone]="toneFor(item.status)" /></td>
                  <td>{{ item.durationMs }}ms</td>
                  <td>{{ item.startedAt }}</td>
                  <td>{{ item.readOnly ? 'read-only' : 'mutating' }}</td>
                </tr>
              }
            </tbody>
          </table>
          @if (!mcpExecutions().length) {
            <p class="muted">No MCP executions yet.</p>
          }
        }
      </article>

      @if (tab() === 'ai') {
        @if (selectedAi(); as item) {
          <article class="card panel">
            <h2 class="panel-title">{{ item.id }}</h2>
            <p class="muted tiny">{{ item.prompt }}</p>
            <div class="block">
              <div class="section-label">Summary</div>
              <p>{{ item.responseSummary || '—' }}</p>
            </div>
            <div class="block">
              <div class="section-label">Findings</div>
              <ul>
                @for (finding of item.findings; track finding) {
                  <li>{{ finding }}</li>
                }
              </ul>
            </div>
          </article>
        }
      }

      @if (tab() === 'mcp') {
        @if (selectedMcp(); as item) {
          <article class="card panel">
            <h2 class="panel-title">{{ item.toolName }}</h2>
            <pre>{{ item.responseJson || item.errorMessage || '—' }}</pre>
          </article>
        }
      }
    </section>
  `,
  styles: [
    `
      .history-layout { display: grid; gap: 0.9rem; }
      .panel { padding: 1rem; }
      .tabs, .actions { display: flex; gap: 0.45rem; flex-wrap: wrap; }
      .tabs { margin-bottom: 0.85rem; }
      .clickable { cursor: pointer; }
      .clickable:hover { background: color-mix(in srgb, var(--accent-soft) 55%, transparent); }
      .row-title { font-weight: 600; }
      .tiny { font-size: 0.74rem; }
      .block { border: 1px solid var(--border); border-radius: 12px; padding: 0.85rem; margin-top: 0.7rem; }
      .section-label { font-size: 0.72rem; text-transform: uppercase; letter-spacing: 0.05em; color: var(--text-subtle); font-weight: 600; margin-bottom: 0.35rem; }
      pre, p, ul { margin: 0; line-height: 1.5; }
      pre { white-space: pre-wrap; word-break: break-word; font-family: "IBM Plex Mono", ui-monospace, monospace; font-size: 0.78rem; color: var(--text-subtle); }
      ul { padding-left: 1.1rem; color: var(--text-subtle); }
    `,
  ],
})
export class ExecutionHistoryPageComponent implements OnInit {
  private readonly mcpApi = inject(McpApiService);
  private readonly aiApi = inject(AiApiService);
  private readonly intelligenceApi = inject(IntelligenceApiService);

  readonly tab = signal<'approvals' | 'ai' | 'mcp'>('approvals');
  readonly approvals = signal<ApprovalResponse[]>([]);
  readonly aiExecutions = signal<AiExecutionResponse[]>([]);
  readonly mcpExecutions = signal<McpExecutionApiModel[]>([]);
  readonly selectedAiId = signal('');
  readonly selectedMcpId = signal('');
  readonly sourceLabel = signal('Loading…');
  readonly approvalMessage = signal('');

  readonly selectedAi = computed(() =>
    this.aiExecutions().find((item) => item.id === this.selectedAiId()),
  );
  readonly selectedMcp = computed(() =>
    this.mcpExecutions().find((item) => item.id === this.selectedMcpId()),
  );

  ngOnInit() {
    this.reload();
  }

  reload() {
    this.intelligenceApi.listApprovals().subscribe((items) => this.approvals.set(items));
    this.aiApi.list().subscribe({
      next: (items) => {
        this.aiExecutions.set(items);
        this.selectedAiId.set(items[0]?.id || '');
        this.sourceLabel.set('Live history from Java APIs');
      },
      error: () => this.sourceLabel.set('Backend unavailable for AI history'),
    });
    this.mcpApi.listExecutions().subscribe((items) => {
      this.mcpExecutions.set(items);
      this.selectedMcpId.set(items[0]?.id || '');
    });
  }

  approve(id: string) {
    this.intelligenceApi.approve(id).subscribe({
      next: () => {
        this.approvalMessage.set('Approval granted.');
        this.reload();
      },
      error: (err) => this.approvalMessage.set(err?.message || 'Approve failed'),
    });
  }

  reject(id: string) {
    this.intelligenceApi.reject(id).subscribe({
      next: () => {
        this.approvalMessage.set('Approval rejected.');
        this.reload();
      },
      error: (err) => this.approvalMessage.set(err?.message || 'Reject failed'),
    });
  }

  execute(id: string) {
    this.intelligenceApi.execute(id).subscribe({
      next: () => {
        this.approvalMessage.set('Approved operation executed through Java MCP authorization.');
        this.reload();
      },
      error: (err) =>
        this.approvalMessage.set(
          err?.error?.message ||
            err?.message ||
            'Execute failed. Linked MCP server/tool may be unavailable.',
        ),
    });
  }

  toneFor(status: string): string {
    switch (status.toUpperCase()) {
      case 'SUCCESS':
      case 'COMPLETED':
      case 'APPROVED':
      case 'EXECUTED':
        return 'ok';
      case 'PENDING':
      case 'RUNNING':
      case 'QUEUED':
      case 'AWAITING_APPROVAL':
        return 'warn';
      case 'FAILED':
      case 'DENIED':
      case 'REJECTED':
      case 'TIMEOUT':
        return 'danger';
      default:
        return 'neutral';
    }
  }
}
