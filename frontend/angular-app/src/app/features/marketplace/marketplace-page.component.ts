import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { LaunchApiService, MarketplaceItem } from '../../core/services/launch-api.service';

@Component({
  selector: 'app-marketplace-page',
  standalone: true,
  imports: [RouterLink],
  template: `
    <section class="page">
      <header class="page-header">
        <div>
          <h1>Integration marketplace</h1>
          <p>Catalog of MCP integrations with capabilities, connection status, and configuration guidance.</p>
        </div>
        <a class="btn" routerLink="/integrations">Manage MCP servers</a>
      </header>

      <div class="grid">
        @for (item of items(); track item.kind) {
          <article class="panel">
            <div class="top">
              <h2>{{ item.name }}</h2>
              <span class="pill" [class.live]="item.connectionStatus === 'CONNECTED'">{{ item.connectionStatus }}</span>
            </div>
            <p>{{ item.description }}</p>
            <div class="muted">Data mode: {{ item.dataMode }}</div>
            <h3>Capabilities</h3>
            <ul>
              @for (cap of item.capabilities; track cap) {
                <li>{{ cap }}</li>
              }
            </ul>
            <h3>Configuration</h3>
            <p class="instructions">{{ item.configurationInstructions }}</p>
            <h3>Available MCP tools</h3>
            <ul class="tools">
              @for (tool of item.availableTools; track tool.name) {
                <li>
                  <strong>{{ tool.name }}</strong>
                  <span class="muted"> · {{ tool.readOnly ? 'read-only' : 'mutating' }} · {{ tool.source }}</span>
                  <div>{{ tool.description }}</div>
                </li>
              }
            </ul>
          </article>
        }
      </div>
      @if (error()) { <p class="err">{{ error() }}</p> }
    </section>
  `,
  styles: `
    .page { display: grid; gap: 1rem; }
    .page-header { display: flex; justify-content: space-between; gap: 1rem; align-items: start; }
    h1, h2, h3 { margin: 0 0 0.4rem; font-family: Sora, sans-serif; }
    p, .muted, li { color: #9db0d0; }
    .grid { display: grid; gap: 1rem; grid-template-columns: repeat(auto-fit, minmax(280px, 1fr)); }
    .panel { border: 1px solid rgba(255,255,255,0.08); border-radius: 16px; padding: 1rem; background: rgba(15,28,46,0.72); display: grid; gap: 0.55rem; }
    .top { display: flex; justify-content: space-between; gap: 0.75rem; align-items: center; }
    .pill { border-radius: 999px; padding: 0.25rem 0.6rem; background: #24344d; font-size: 0.75rem; }
    .pill.live { background: rgba(61,214,198,0.2); color: #9fe7dc; }
    .btn { border: 0; border-radius: 10px; padding: 0.55rem 0.8rem; font-weight: 600; background: #24344d; color: #e8eefc; text-decoration: none; }
    .instructions { font-size: 0.9rem; }
    .tools { margin: 0; padding-left: 1.1rem; display: grid; gap: 0.45rem; }
    .err { color: #ffb4b4; }
  `,
})
export class MarketplacePageComponent implements OnInit {
  private readonly api = inject(LaunchApiService);
  readonly items = signal<MarketplaceItem[]>([]);
  readonly error = signal('');

  ngOnInit() {
    this.api.marketplace().subscribe({
      next: (items) => {
        this.items.set(items);
        this.api.track('marketplace_viewed', 'INTEGRATION_USAGE').subscribe();
      },
      error: (err) => this.error.set(err?.error?.message || 'Failed to load marketplace'),
    });
  }
}
