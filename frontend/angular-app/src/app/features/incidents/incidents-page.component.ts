import { Component, computed, inject, signal } from '@angular/core';
import { MockPlatformService } from '../../core/services/mock-platform.service';
import {
  AnalysisResponse,
  IntelligenceApiService,
} from '../../core/services/intelligence-api.service';
import { RcaApiService, RcaResponse } from '../../core/services/rca-api.service';
import { WorkspaceStateService } from '../../core/state/workspace-state.service';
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
      <span class="chip">Investigate opens approval records for risky actions</span>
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
              <button class="btn btn-primary" type="button" [disabled]="busy()" (click)="investigate(incident)">
                Heuristic investigate
              </button>
              <button class="btn" type="button" [disabled]="busy()" (click)="runRca(incident)">
                Full RCA
              </button>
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

          @if (analysis(); as result) {
            <div class="analysis">
              <h3 class="panel-title">Heuristic investigation · {{ result.dataMode }}</h3>
              <p>{{ result.summary }}</p>
              <div class="section-label">Findings</div>
              <ul>
                @for (finding of result.findings; track finding) {
                  <li>{{ finding }}</li>
                }
              </ul>
              <div class="section-label">Recommendations</div>
              <ul>
                @for (rec of result.recommendations; track rec) {
                  <li>{{ rec }}</li>
                }
              </ul>
              @if (result.proposedActions.length) {
                <div class="section-label">Proposed actions queued for approval</div>
                <ul>
                  @for (action of result.proposedActions; track action.operationName) {
                    <li>{{ action.operationName }} · {{ action.riskLevel }} · {{ action.description }}</li>
                  }
                </ul>
              }
            </div>
          }
          @if (rca(); as result) {
            <div class="analysis">
              <h3 class="panel-title">RCA · {{ result.dataMode }} · {{ result.status }}</h3>
              <p>{{ result.rootCauseSummary }}</p>
              <div class="section-label">Confirmed findings</div>
              <ul>
                @for (finding of result.confirmedFindings; track finding) {
                  <li>{{ finding }}</li>
                }
              </ul>
              <div class="section-label">AI hypotheses (unverified)</div>
              <ul>
                @for (item of result.hypotheses; track item) {
                  <li>{{ item }}</li>
                }
              </ul>
              <div class="section-label">Recommendations</div>
              <ul>
                @for (rec of result.recommendations; track rec) {
                  <li>{{ rec }}</li>
                }
              </ul>
              <p class="tiny muted">
                Tokens {{ result.promptTokens || 0 }}/{{ result.completionTokens || 0 }}
                · est. USD {{ result.estimatedCostUsd || 0 }}
              </p>
            </div>
          }
          @if (errorMessage()) {
            <p class="muted">{{ errorMessage() }}</p>
          }
        </article>
      }
    </section>
  `,
  styles: [
    `
      .incident-layout { display: grid; gap: 0.9rem; }
      .panel { padding: 1rem; }
      .clickable { cursor: pointer; }
      .clickable:hover { background: color-mix(in srgb, var(--accent-soft) 55%, transparent); }
      .detail-head { display: flex; justify-content: space-between; gap: 1rem; margin-bottom: 0.9rem; }
      .badges { display: flex; gap: 0.4rem; align-items: center; flex-wrap: wrap; }
      .detail-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 0.8rem; }
      .block, .analysis { border: 1px solid var(--border); border-radius: 12px; padding: 0.85rem; background: color-mix(in srgb, var(--bg-soft) 75%, transparent); }
      .analysis { margin-top: 0.9rem; }
      .span-2 { grid-column: span 2; }
      .section-label { font-size: 0.72rem; text-transform: uppercase; letter-spacing: 0.05em; color: var(--text-subtle); font-weight: 600; margin: 0.45rem 0; }
      p, ul { margin: 0; line-height: 1.5; font-size: 0.9rem; }
      ul { padding-left: 1.1rem; color: var(--text-subtle); }
      .tiny { font-size: 0.74rem; }
      @media (max-width: 900px) {
        .detail-grid { grid-template-columns: 1fr; }
        .span-2 { grid-column: auto; }
      }
    `,
  ],
})
export class IncidentsPageComponent {
  readonly data = inject(MockPlatformService);
  private readonly intelligence = inject(IntelligenceApiService);
  private readonly rcaApi = inject(RcaApiService);
  private readonly workspace = inject(WorkspaceStateService);

  readonly selectedId = signal('i1');
  readonly busy = signal(false);
  readonly analysis = signal<AnalysisResponse | null>(null);
  readonly rca = signal<RcaResponse | null>(null);
  readonly errorMessage = signal('');

  readonly selected = computed(() =>
    this.data.incidents().find((incident) => incident.id === this.selectedId()),
  );

  investigate(incident: {
    title: string;
    affectedService: string;
    possibleRootCause: string;
    aiSummary: string;
  }) {
    this.busy.set(true);
    this.errorMessage.set('');
    this.intelligence
      .investigateIncident({
        serviceName: incident.affectedService,
        environment: this.workspace.selectedEnvironment(),
        rawEvidence: `${incident.title}. ${incident.possibleRootCause}. ${incident.aiSummary}`,
      })
      .subscribe((result) => {
        this.busy.set(false);
        if (!result) {
          this.errorMessage.set('Intelligence API unavailable. Start the Java backend to investigate incidents.');
          this.analysis.set(null);
          return;
        }
        this.analysis.set(result);
      });
  }

  runRca(incident: {
    title: string;
    affectedService: string;
    possibleRootCause: string;
    aiSummary: string;
  }) {
    this.busy.set(true);
    this.errorMessage.set('');
    this.rcaApi
      .investigate({
        title: incident.title,
        incidentSummary: `${incident.title}. ${incident.aiSummary}`,
        affectedService: incident.affectedService,
        environment: this.workspace.selectedEnvironment(),
        logsEvidence: incident.possibleRootCause,
        deploymentEvidence: 'Recent deploy suspected; attach changelog for stronger confirmation.',
        metricsEvidence: 'Error rate elevated in mock incident context.',
      })
      .subscribe({
        next: (result) => {
          this.busy.set(false);
          this.rca.set(result);
        },
        error: (err) => {
          this.busy.set(false);
          this.errorMessage.set(err?.error?.message || err?.message || 'RCA request failed');
        },
      });
  }
}
