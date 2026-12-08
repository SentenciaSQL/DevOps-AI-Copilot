import { Component, inject, OnInit, signal } from '@angular/core';
import { JsonPipe } from '@angular/common';
import { ObservabilityApiService } from '../../core/services/observability-api.service';

@Component({
  selector: 'app-observability-page',
  standalone: true,
  imports: [JsonPipe],
  template: `
    <section class="page">
      <header class="page-header">
        <div>
          <h1>Observability</h1>
          <p>Platform health, MCP/AI activity, audit trail, and Prometheus scrape endpoint.</p>
        </div>
        <button class="btn" type="button" (click)="reload()">Refresh</button>
      </header>

      @if (error()) {
        <div class="banner error">{{ error() }}</div>
      }

      @if (dashboard(); as data) {
        <div class="grid">
          <article class="panel">
            <h2>Service health</h2>
            <pre>{{ data['services'] | json }}</pre>
          </article>
          <article class="panel">
            <h2>Platform metrics</h2>
            <pre>{{ data['metrics'] | json }}</pre>
          </article>
          <article class="panel">
            <h2>Alerts</h2>
            <pre>{{ data['alerts'] | json }}</pre>
          </article>
          <article class="panel">
            <h2>Prometheus</h2>
            <p>Scrape path: <code>{{ data['prometheusScrape'] }}</code></p>
            <p class="muted">Wire Grafana to Prometheus for richer charts. This page stays readable without DevOps expertise.</p>
          </article>
        </div>
      }

      <article class="panel">
        <h2>Recent audit events</h2>
        <pre>{{ audit() | json }}</pre>
      </article>
    </section>
  `,
  styles: `
    .page { display: grid; gap: 1rem; }
    .page-header { display: flex; justify-content: space-between; gap: 1rem; align-items: start; }
    h1 { margin: 0 0 0.35rem; font-family: Sora, sans-serif; }
    p { margin: 0; color: #9db0d0; }
    .grid { display: grid; gap: 1rem; grid-template-columns: repeat(auto-fit, minmax(240px, 1fr)); }
    .panel {
      border: 1px solid rgba(255,255,255,0.08);
      border-radius: 16px;
      padding: 1rem;
      background: rgba(15, 28, 46, 0.7);
    }
    pre {
      white-space: pre-wrap;
      word-break: break-word;
      font-family: 'IBM Plex Mono', monospace;
      font-size: 0.8rem;
      color: #d7e3f8;
    }
    .btn {
      border: 0; border-radius: 10px; padding: 0.65rem 0.9rem;
      background: #3dd6c6; color: #04201c; font-weight: 600; cursor: pointer;
    }
    .banner.error {
      background: rgba(255,90,90,0.12); color: #ffb4b4; padding: 0.75rem; border-radius: 12px;
    }
    .muted { color: #9db0d0; font-size: 0.9rem; }
  `,
})
export class ObservabilityPageComponent implements OnInit {
  private readonly api = inject(ObservabilityApiService);
  readonly dashboard = signal<Record<string, unknown> | null>(null);
  readonly audit = signal<Array<Record<string, unknown>>>([]);
  readonly error = signal<string | null>(null);

  ngOnInit(): void {
    this.reload();
  }

  reload(): void {
    this.error.set(null);
    this.api.dashboard().subscribe({
      next: (data) => this.dashboard.set(data),
      error: (err) => this.error.set(err?.message || 'Failed to load observability dashboard'),
    });
    this.api.audit().subscribe({
      next: (items) => this.audit.set(items),
      error: () => this.audit.set([]),
    });
  }
}
