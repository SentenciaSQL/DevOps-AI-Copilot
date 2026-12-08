import { Component, computed, inject, signal } from '@angular/core';
import { MockPlatformService } from '../../core/services/mock-platform.service';
import {
  AnalysisResponse,
  IntelligenceApiService,
} from '../../core/services/intelligence-api.service';
import { WorkspaceStateService } from '../../core/state/workspace-state.service';
import { PageHeaderComponent } from '../../shared/components/page-header.component';
import { StatusBadgeComponent } from '../../shared/components/status-badge.component';
import { LogViewerComponent } from '../../shared/components/log-viewer.component';

@Component({
  selector: 'app-pipelines-page',
  standalone: true,
  imports: [PageHeaderComponent, StatusBadgeComponent, LogViewerComponent],
  template: `
    <app-page-header
      title="Pipelines"
      subtitle="CI/CD runs across connected repositories and Jenkins jobs."
    >
      <span class="chip">Inventory may be simulated until live Jenkins MCP is connected</span>
    </app-page-header>

    <section class="pipeline-layout">
      <article class="card panel">
        <table class="table">
          <thead>
            <tr>
              <th>Pipeline</th>
              <th>Repository</th>
              <th>Branch</th>
              <th>Build</th>
              <th>Status</th>
              <th>Duration</th>
              <th>Last run</th>
              <th>Env</th>
            </tr>
          </thead>
          <tbody>
            @for (pipeline of data.pipelines(); track pipeline.id) {
              <tr class="clickable" (click)="selectedId.set(pipeline.id)">
                <td>{{ pipeline.name }}</td>
                <td>{{ pipeline.repository }}</td>
                <td>{{ pipeline.branch }}</td>
                <td>#{{ pipeline.buildNumber }}</td>
                <td><app-status-badge [label]="pipeline.status" [tone]="pipeline.status" /></td>
                <td>{{ pipeline.duration }}</td>
                <td>{{ pipeline.lastExecution }}</td>
                <td>{{ pipeline.environment }}</td>
              </tr>
            }
          </tbody>
        </table>
      </article>

      @if (selected(); as pipeline) {
        <article class="card panel">
          <div class="detail-head">
            <div>
              <h2 class="panel-title">{{ pipeline.name }} #{{ pipeline.buildNumber }}</h2>
              <p class="muted tiny">{{ pipeline.repository }} · {{ pipeline.branch }}</p>
            </div>
            <div class="actions">
              <app-status-badge [label]="pipeline.status" [tone]="pipeline.status" />
              <button class="btn btn-primary" type="button" [disabled]="busy()" (click)="analyze(pipeline.logs, pipeline.name)">
                Analyze with AI
              </button>
            </div>
          </div>

          <div class="stages">
            @for (stage of pipeline.stages; track stage.name) {
              <div class="stage">
                <div class="stage-name">{{ stage.name }}</div>
                <app-status-badge [label]="stage.status" [tone]="stage.status" />
                <div class="muted tiny">{{ stage.duration }}</div>
              </div>
            }
          </div>

          <app-log-viewer [content]="pipeline.logs" title="Pipeline execution logs" />

          @if (analysis(); as result) {
            <div class="analysis">
              <h3 class="panel-title">Intelligence result · {{ result.dataMode }}</h3>
              <p>{{ result.summary }}</p>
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
      .pipeline-layout { display: grid; gap: 0.9rem; }
      .panel { padding: 1rem; }
      .clickable { cursor: pointer; }
      .clickable:hover { background: color-mix(in srgb, var(--accent-soft) 55%, transparent); }
      .detail-head, .actions { display: flex; justify-content: space-between; gap: 1rem; align-items: center; }
      .stages { display: grid; grid-template-columns: repeat(auto-fit, minmax(140px, 1fr)); gap: 0.55rem; margin-bottom: 0.9rem; }
      .stage { border: 1px solid var(--border); border-radius: 12px; padding: 0.7rem; display: grid; gap: 0.35rem; background: color-mix(in srgb, var(--bg-soft) 75%, transparent); }
      .stage-name { font-weight: 600; font-size: 0.86rem; }
      .tiny { font-size: 0.74rem; }
      .analysis { margin-top: 0.9rem; border: 1px solid var(--border); border-radius: 12px; padding: 0.85rem; }
      .section-label { margin-top: 0.6rem; font-size: 0.72rem; text-transform: uppercase; letter-spacing: 0.05em; color: var(--text-subtle); font-weight: 600; }
      ul { margin: 0.35rem 0 0; padding-left: 1.1rem; color: var(--text-subtle); }
    `,
  ],
})
export class PipelinesPageComponent {
  readonly data = inject(MockPlatformService);
  private readonly intelligence = inject(IntelligenceApiService);
  private readonly workspace = inject(WorkspaceStateService);

  readonly selectedId = signal('p2');
  readonly busy = signal(false);
  readonly analysis = signal<AnalysisResponse | null>(null);
  readonly errorMessage = signal('');

  readonly selected = computed(() =>
    this.data.pipelines().find((pipeline) => pipeline.id === this.selectedId()),
  );

  analyze(logs: string, name: string) {
    this.busy.set(true);
    this.errorMessage.set('');
    this.intelligence
      .analyzePipeline({
        serviceName: name,
        environment: this.workspace.selectedEnvironment(),
        rawEvidence: logs,
      })
      .subscribe((result) => {
        this.busy.set(false);
        if (!result) {
          this.errorMessage.set('Intelligence API unavailable. Start the Java backend to analyze pipelines.');
          this.analysis.set(null);
          return;
        }
        this.analysis.set(result);
      });
  }
}
