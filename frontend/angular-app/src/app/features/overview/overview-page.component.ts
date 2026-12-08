import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MockPlatformService } from '../../core/services/mock-platform.service';
import { MetricCardComponent } from '../../shared/components/metric-card.component';
import { PageHeaderComponent } from '../../shared/components/page-header.component';
import { StatusBadgeComponent } from '../../shared/components/status-badge.component';
import { LineChartComponent } from '../../shared/components/line-chart.component';

@Component({
  selector: 'app-overview-page',
  standalone: true,
  imports: [
    RouterLink,
    MetricCardComponent,
    PageHeaderComponent,
    StatusBadgeComponent,
    LineChartComponent,
  ],
  template: `
    <app-page-header
      title="Overview"
      subtitle="Operational snapshot for the selected project and environment."
    >
      <a class="btn" routerLink="/ai-copilot">Ask Copilot</a>
    </app-page-header>

    <section class="grid-metrics mb-4">
      @for (metric of data.metrics(); track metric.title) {
        <app-metric-card
          [title]="metric.title"
          [value]="metric.value"
          [delta]="metric.delta"
          [tone]="metric.tone"
        />
      }
    </section>

    <section class="overview-grid">
      <article class="card panel">
        <h2 class="panel-title">Pipeline success rate</h2>
        <app-line-chart [values]="data.pipelineSuccessSeries()" color="#5b8def" />
      </article>

      <article class="card panel">
        <h2 class="panel-title">Open incidents (7 days)</h2>
        <app-line-chart
          [values]="data.incidentTrendSeries()"
          color="#e84e6c"
          areaColor="rgba(232, 78, 108, 0.16)"
        />
      </article>

      <article class="card panel">
        <div class="panel-head">
          <h2 class="panel-title">Active deployments</h2>
          <a class="btn" routerLink="/infrastructure">View infra</a>
        </div>
        <div class="stack">
          @for (item of data.deployments(); track item.id) {
            <div class="row-item">
              <div>
                <div class="row-title">{{ item.service }}</div>
                <div class="muted tiny">{{ item.version }} · {{ item.environment }}</div>
              </div>
              <div class="row-meta">
                <app-status-badge [label]="item.status" [tone]="item.status" />
                <span class="muted tiny">{{ item.updatedAt }}</span>
              </div>
            </div>
          }
        </div>
      </article>

      <article class="card panel">
        <div class="panel-head">
          <h2 class="panel-title">Connected integrations</h2>
          <a class="btn" routerLink="/integrations">Manage</a>
        </div>
        <div class="stack">
          @for (item of data.integrations(); track item.id) {
            <div class="row-item">
              <div>
                <div class="row-title">{{ item.name }}</div>
                <div class="muted tiny">{{ item.transport }} · {{ item.tools.length }} tools</div>
              </div>
              <app-status-badge [label]="item.status" [tone]="item.status" />
            </div>
          }
        </div>
      </article>

      <article class="card panel span-2">
        <div class="panel-head">
          <h2 class="panel-title">Recent AI activity</h2>
          <a class="btn" routerLink="/history">History</a>
        </div>
        <div class="activity-grid">
          @for (activity of data.activities(); track activity.id) {
            <div class="activity-card">
              <div class="activity-top">
                <span class="chip">{{ activity.category }}</span>
                <span class="muted tiny">{{ activity.time }}</span>
              </div>
              <div class="row-title">{{ activity.title }}</div>
              <p class="muted activity-copy">{{ activity.summary }}</p>
            </div>
          }
        </div>
      </article>

      <article class="card panel span-2">
        <div class="panel-head">
          <h2 class="panel-title">Recent incidents</h2>
          <a class="btn" routerLink="/incidents">Open incidents</a>
        </div>
        <table class="table">
          <thead>
            <tr>
              <th>Incident</th>
              <th>Service</th>
              <th>Severity</th>
              <th>Status</th>
              <th>Detected</th>
            </tr>
          </thead>
          <tbody>
            @for (incident of data.incidents(); track incident.id) {
              <tr>
                <td>{{ incident.title }}</td>
                <td>{{ incident.affectedService }}</td>
                <td><app-status-badge [label]="incident.severity" [tone]="incident.severity" /></td>
                <td><app-status-badge [label]="incident.status" [tone]="incident.status" /></td>
                <td class="muted">{{ incident.detectedAt }}</td>
              </tr>
            }
          </tbody>
        </table>
      </article>
    </section>
  `,
  styles: [
    `
      .overview-grid {
        display: grid;
        gap: 0.9rem;
        grid-template-columns: repeat(2, minmax(0, 1fr));
      }

      .panel {
        padding: 1rem;
      }

      .panel-head {
        display: flex;
        justify-content: space-between;
        gap: 0.75rem;
        align-items: center;
        margin-bottom: 0.35rem;
      }

      .span-2 {
        grid-column: span 2;
      }

      .stack {
        display: grid;
        gap: 0.55rem;
      }

      .row-item {
        display: flex;
        justify-content: space-between;
        gap: 0.75rem;
        align-items: center;
        border: 1px solid var(--border);
        border-radius: 12px;
        padding: 0.7rem 0.8rem;
        background: color-mix(in srgb, var(--bg-soft) 80%, transparent);
      }

      .row-title {
        font-size: 0.9rem;
        font-weight: 600;
      }

      .row-meta {
        display: grid;
        justify-items: end;
        gap: 0.25rem;
      }

      .tiny {
        font-size: 0.74rem;
      }

      .activity-grid {
        display: grid;
        gap: 0.7rem;
        grid-template-columns: repeat(2, minmax(0, 1fr));
      }

      .activity-card {
        border: 1px solid var(--border);
        border-radius: 12px;
        padding: 0.8rem;
        background: color-mix(in srgb, var(--bg-soft) 75%, transparent);
      }

      .activity-top {
        display: flex;
        justify-content: space-between;
        margin-bottom: 0.45rem;
      }

      .activity-copy {
        margin: 0.35rem 0 0;
        font-size: 0.84rem;
        line-height: 1.45;
      }

      @media (max-width: 980px) {
        .overview-grid,
        .activity-grid {
          grid-template-columns: 1fr;
        }

        .span-2 {
          grid-column: span 1;
        }
      }
    `,
  ],
})
export class OverviewPageComponent {
  readonly data = inject(MockPlatformService);
}
