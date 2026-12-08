import { Component, computed, inject, signal } from '@angular/core';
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
      subtitle="Audit AI runs, tool usage, and approval outcomes."
    >
      <span class="chip">Simulated execution ledger</span>
    </app-page-header>

    <section class="history-layout">
      <article class="card panel">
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
              <tr class="clickable" (click)="selectedId.set(item.id)">
                <td>{{ item.prompt }}</td>
                <td><app-status-badge [label]="item.status" [tone]="item.status" /></td>
                <td>{{ item.provider }}</td>
                <td>{{ item.startedAt }}</td>
                <td>{{ item.requiresApproval ? 'Required' : 'Not required' }}</td>
              </tr>
            }
          </tbody>
        </table>
      </article>

      @if (selected(); as item) {
        <article class="card panel">
          <div class="detail-head">
            <div>
              <h2 class="panel-title">{{ item.id }}</h2>
              <p class="muted tiny">{{ item.prompt }}</p>
            </div>
            <app-status-badge [label]="item.status" [tone]="item.status" />
          </div>

          <div class="meta-grid">
            <div>
              <div class="muted tiny">Provider</div>
              <div>{{ item.provider }}</div>
            </div>
            <div>
              <div class="muted tiny">Started</div>
              <div>{{ item.startedAt }}</div>
            </div>
            <div>
              <div class="muted tiny">Finished</div>
              <div>{{ item.finishedAt || '—' }}</div>
            </div>
            <div>
              <div class="muted tiny">Risk</div>
              <div>{{ item.riskLevel || 'n/a' }}</div>
            </div>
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

      p {
        margin: 0;
        line-height: 1.5;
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
export class ExecutionHistoryPageComponent {
  readonly data = inject(MockPlatformService);
  readonly selectedId = signal('ex-1002');

  readonly selected = computed(() =>
    this.data.executions().find((item) => item.id === this.selectedId()),
  );
}
