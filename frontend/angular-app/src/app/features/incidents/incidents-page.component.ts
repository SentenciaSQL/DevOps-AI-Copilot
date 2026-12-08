import { Component, computed, inject, signal } from '@angular/core';
import { MockPlatformService } from '../../core/services/mock-platform.service';
import { PageHeaderComponent } from '../../shared/components/page-header.component';
import { StatusBadgeComponent } from '../../shared/components/status-badge.component';

@Component({
  selector: 'app-incidents-page',
  standalone: true,
  imports: [PageHeaderComponent, StatusBadgeComponent],
  template: `
    <app-page-header
      title="Incidents"
      subtitle="Track severity, root-cause hypotheses, and AI investigation summaries."
    >
      <span class="chip">Simulated incident board</span>
    </app-page-header>

    <section class="incident-layout">
      <article class="card panel">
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
              <tr class="clickable" (click)="selectedId.set(incident.id)">
                <td>{{ incident.title }}</td>
                <td>{{ incident.affectedService }}</td>
                <td><app-status-badge [label]="incident.severity" [tone]="incident.severity" /></td>
                <td><app-status-badge [label]="incident.status" [tone]="incident.status" /></td>
                <td>{{ incident.detectedAt }}</td>
              </tr>
            }
          </tbody>
        </table>
      </article>

      @if (selected(); as incident) {
        <article class="card panel">
          <div class="detail-head">
            <div>
              <h2 class="panel-title">{{ incident.title }}</h2>
              <p class="muted tiny">Affected service · {{ incident.affectedService }}</p>
            </div>
            <div class="badges">
              <app-status-badge [label]="incident.severity" [tone]="incident.severity" />
              <app-status-badge [label]="incident.status" [tone]="incident.status" />
            </div>
          </div>

          <div class="detail-grid">
            <div class="block">
              <div class="section-label">Possible root cause</div>
              <p>{{ incident.possibleRootCause }}</p>
            </div>
            <div class="block">
              <div class="section-label">AI investigation summary</div>
              <p>{{ incident.aiSummary }}</p>
            </div>
            <div class="block span-2">
              <div class="section-label">Recommended actions</div>
              <ul>
                @for (action of incident.recommendedActions; track action) {
                  <li>{{ action }}</li>
                }
              </ul>
            </div>
          </div>
        </article>
      }
    </section>
  `,
  styles: [
    `
      .incident-layout {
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
        margin-bottom: 0.9rem;
      }

      .badges {
        display: flex;
        gap: 0.4rem;
        align-items: start;
      }

      .detail-grid {
        display: grid;
        grid-template-columns: repeat(2, minmax(0, 1fr));
        gap: 0.8rem;
      }

      .block {
        border: 1px solid var(--border);
        border-radius: 12px;
        padding: 0.85rem;
        background: color-mix(in srgb, var(--bg-soft) 75%, transparent);
      }

      .span-2 {
        grid-column: span 2;
      }

      .section-label {
        font-size: 0.72rem;
        text-transform: uppercase;
        letter-spacing: 0.05em;
        color: var(--text-subtle);
        font-weight: 600;
        margin-bottom: 0.4rem;
      }

      p,
      ul {
        margin: 0;
        line-height: 1.5;
        font-size: 0.9rem;
      }

      ul {
        padding-left: 1.1rem;
        color: var(--text-subtle);
      }

      .tiny {
        font-size: 0.74rem;
      }

      @media (max-width: 900px) {
        .detail-grid {
          grid-template-columns: 1fr;
        }

        .span-2 {
          grid-column: auto;
        }
      }
    `,
  ],
})
export class IncidentsPageComponent {
  readonly data = inject(MockPlatformService);
  readonly selectedId = signal('i1');

  readonly selected = computed(() =>
    this.data.incidents().find((incident) => incident.id === this.selectedId()),
  );
}
