import { Component, OnInit, inject, signal } from '@angular/core';
import { JsonPipe, KeyValuePipe } from '@angular/common';
import { AnalyticsSummary, LaunchApiService } from '../../core/services/launch-api.service';

@Component({
  selector: 'app-analytics-page',
  standalone: true,
  imports: [JsonPipe, KeyValuePipe],
  template: `
    <section class="page">
      <header class="page-header">
        <div>
          <h1>Product analytics</h1>
          <p>User activity, AI usage, MCP execution statistics, and operational totals for the last 7 days.</p>
        </div>
      </header>

      @if (summary(); as s) {
        <div class="metrics">
          <article class="metric"><div class="label">Events (7d)</div><div class="value">{{ s.eventsLast7Days }}</div></article>
          <article class="metric"><div class="label">AI usage</div><div class="value">{{ s.aiEventsLast7Days }}</div></article>
          <article class="metric"><div class="label">MCP stats</div><div class="value">{{ s.mcpEventsLast7Days }}</div></article>
          <article class="metric"><div class="label">Integrations</div><div class="value">{{ s.integrationEventsLast7Days }}</div></article>
          <article class="metric"><div class="label">User activity</div><div class="value">{{ s.userActivityLast7Days }}</div></article>
        </div>

        <article class="panel">
          <h2>Top events</h2>
          <ul>
            @for (entry of s.topEvents | keyvalue; track entry.key) {
              <li><strong>{{ entry.key }}</strong> — {{ entry.value }}</li>
            }
          </ul>
        </article>

        <article class="panel">
          <h2>Operational metrics</h2>
          <pre>{{ s.operational | json }}</pre>
        </article>
      }

      @if (redis(); as r) {
        <article class="panel">
          <h2>Redis (admin)</h2>
          <pre>{{ r | json }}</pre>
        </article>
      }

      @if (error()) { <p class="err">{{ error() }}</p> }
    </section>
  `,
  styles: `
    .page { display: grid; gap: 1rem; }
    h1, h2 { margin: 0 0 0.4rem; font-family: Sora, sans-serif; }
    p, li { color: #9db0d0; }
    .metrics { display: grid; gap: 0.75rem; grid-template-columns: repeat(auto-fit, minmax(140px, 1fr)); }
    .metric, .panel { border: 1px solid rgba(255,255,255,0.08); border-radius: 16px; padding: 1rem; background: rgba(15,28,46,0.72); }
    .label { color: #9db0d0; font-size: 0.8rem; }
    .value { font-size: 1.6rem; font-family: Sora, sans-serif; margin-top: 0.35rem; }
    pre { white-space: pre-wrap; font-family: 'IBM Plex Mono', monospace; font-size: 0.8rem; color: #c7d7f2; }
    .err { color: #ffb4b4; }
  `,
})
export class AnalyticsPageComponent implements OnInit {
  private readonly api = inject(LaunchApiService);
  readonly summary = signal<AnalyticsSummary | null>(null);
  readonly redis = signal<Record<string, unknown> | null>(null);
  readonly error = signal('');

  ngOnInit() {
    this.api.analyticsSummary().subscribe({
      next: (s) => this.summary.set(s),
      error: (err) => this.error.set(err?.error?.message || 'Failed to load analytics'),
    });
    this.api.redisStatus().subscribe({
      next: (r) => this.redis.set(r),
      error: () => this.redis.set(null),
    });
  }
}
