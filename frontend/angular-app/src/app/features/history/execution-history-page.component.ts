import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { McpApiService, McpExecutionApiModel } from '../../core/services/mcp-api.service';
import { MockPlatformService } from '../../core/services/mock-platform.service';
import { PageHeaderComponent } from '../../shared/components/page-header.component';
import { StatusBadgeComponent } from '../../shared/components/status-badge.component';

@Component({
  selector: 'app-execution-history-page',
  standalone: true,
  imports: [PageHeaderComponent, StatusBadgeComponent],
  template: `
    <app-page-header
      title="Execution History"
      subtitle="Audit MCP tool runs and AI execution outcomes."
    >
      <span class="chip">{{ sourceLabel() }}</span>
    </app-page-header>

    <section class="history-layout">
      <article class="card panel">
        <div class="tabs">
          <button class="btn" type="button" [class.btn-primary]="tab() === 'mcp'" (click)="tab.set('mcp')">
            MCP executions
          </button>
          <button class="btn" type="button" [class.btn-primary]="tab() === 'ai'" (click)="tab.set('ai')">
            AI executions (simulated)
          </button>
        </div>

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
            <p class="muted">No MCP executions yet. Run test/discover/execute from MCP Integrations.</p>
          }
        } @else {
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
              @for (item of data.executions(); track item.id) {
                <tr class="clickable" (click)="selectedAiId.set(item.id)">
                  <td>{{ item.prompt }}</td>
                  <td><app-status-badge [label]="item.status" [tone]="item.status" /></td>
                  <td>{{ item.provider }}</td>
                  <td>{{ item.startedAt }}</td>
                  <td>{{ item.requiresApproval ? 'Required' : 'Not required' }}</td>
                </tr>
              }
            </tbody>
          </table>
        }
      </article>

      @if (tab() === 'mcp') {
        @if (selectedMcp(); as item) {
          <article class="card panel">
            <div class="detail-head">
              <div>
                <h2 class="panel-title">{{ item.id }}</h2>
                <p class="muted tiny">{{ item.toolName }}</p>
              </div>
              <app-status-badge [label]="item.status" [tone]="toneFor(item.status)" />
            </div>
            <div class="meta-grid">
              <div>
                <div class="muted tiny">Server</div>
                <div>{{ item.serverId }}</div>
              </div>
              <div>
                <div class="muted tiny">Duration</div>
                <div>{{ item.durationMs }}ms</div>
              </div>
              <div>
                <div class="muted tiny">Started</div>
                <div>{{ item.startedAt }}</div>
              </div>
              <div>
                <div class="muted tiny">Finished</div>
                <div>{{ item.finishedAt || '—' }}</div>
              </div>
            </div>
            <div class="block">
              <div class="section-label">Request</div>
              <pre>{{ item.requestJson || '{}' }}</pre>
            </div>
            <div class="block">
              <div class="section-label">Response</div>
              <pre>{{ item.responseJson || item.errorMessage || '—' }}</pre>
            </div>
          </article>
        }
      } @else if (selectedAi(); as item) {
        <article class="card panel">
          <div class="detail-head">
            <div>
              <h2 class="panel-title">{{ item.id }}</h2>
              <p class="muted tiny">{{ item.prompt }}</p>
            </div>
            <app-status-badge [label]="item.status" [tone]="item.status" />
          </div>
          <div class="block">
            <div class="section-label">Summary</div>
            <p>{{ item.summary }}</p>
          </div>
          <div class="block">
            <div class="section-label">Tools used</div>
            <div class="chip-list">
              @for (tool of item.toolsUsed; track tool) {
                <span class="chip">{{ tool }}</span>
              }
            </div>
          </div>
        </article>
      }
    </section>
  `,
  styles: [
    `
      .history-layout {
        display: grid;
        gap: 0.9rem;
      }

      .panel {
        padding: 1rem;
      }

      .tabs {
        display: flex;
        gap: 0.45rem;
        margin-bottom: 0.85rem;
      }

      .clickable {
        cursor: pointer;
      }

      .clickable:hover {
        background: color-mix(in srgb, var(--accent-soft) 55%, transparent);
      }

      .detail-head {
        display: flex;
        justify-content: space-between;
        gap: 1rem;
        margin-bottom: 0.85rem;
      }

      .meta-grid {
        display: grid;
        grid-template-columns: repeat(4, minmax(0, 1fr));
        gap: 0.7rem;
        margin-bottom: 0.85rem;
      }

      .block {
        border: 1px solid var(--border);
        border-radius: 12px;
        padding: 0.85rem;
        margin-bottom: 0.7rem;
        background: color-mix(in srgb, var(--bg-soft) 75%, transparent);
      }

      .section-label {
        font-size: 0.72rem;
        text-transform: uppercase;
        letter-spacing: 0.05em;
        color: var(--text-subtle);
        font-weight: 600;
        margin-bottom: 0.35rem;
      }

      p,
      pre {
        margin: 0;
        line-height: 1.5;
      }

      pre {
        white-space: pre-wrap;
        word-break: break-word;
        font-family: "IBM Plex Mono", ui-monospace, monospace;
        font-size: 0.78rem;
        color: var(--text-subtle);
      }

      .chip-list {
        display: flex;
        flex-wrap: wrap;
        gap: 0.35rem;
      }

      .tiny {
        font-size: 0.74rem;
      }

      @media (max-width: 900px) {
        .meta-grid {
          grid-template-columns: repeat(2, minmax(0, 1fr));
        }
      }
    `,
  ],
})
export class ExecutionHistoryPageComponent implements OnInit {
  readonly data = inject(MockPlatformService);
  private readonly api = inject(McpApiService);

  readonly tab = signal<'mcp' | 'ai'>('mcp');
  readonly mcpExecutions = signal<McpExecutionApiModel[]>([]);
  readonly selectedMcpId = signal('');
  readonly selectedAiId = signal('ex-1002');
  readonly sourceLabel = signal('Loading…');

  readonly selectedMcp = computed(() =>
    this.mcpExecutions().find((item) => item.id === this.selectedMcpId()),
  );

  readonly selectedAi = computed(() =>
    this.data.executions().find((item) => item.id === this.selectedAiId()),
  );

  ngOnInit() {
    this.api.listExecutions().subscribe((items) => {
      this.mcpExecutions.set(items);
      this.selectedMcpId.set(items[0]?.id || '');
      this.sourceLabel.set(
        items.length
          ? 'MCP history from Java backend'
          : 'MCP history empty or backend offline',
      );
    });
  }

  toneFor(status: string): string {
    switch (status.toUpperCase()) {
      case 'SUCCESS':
        return 'ok';
      case 'DENIED':
      case 'FAILED':
      case 'TIMEOUT':
        return 'danger';
      default:
        return 'neutral';
    }
  }
}
