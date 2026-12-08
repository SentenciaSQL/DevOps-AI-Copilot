import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { McpApiService } from '../../core/services/mcp-api.service';
import { MockPlatformService } from '../../core/services/mock-platform.service';
import { McpIntegration } from '../../core/models/platform.models';
import { PageHeaderComponent } from '../../shared/components/page-header.component';
import { StatusBadgeComponent } from '../../shared/components/status-badge.component';

type IntegrationView = McpIntegration & { dataMode?: string };

@Component({
  selector: 'app-integrations-page',
  standalone: true,
  imports: [ReactiveFormsModule, PageHeaderComponent, StatusBadgeComponent],
  template: `
    <app-page-header
      title="MCP Integrations"
      subtitle="Register MCP servers, inspect tools, and monitor connection health."
    >
      <button class="btn btn-primary" type="button" (click)="showForm.set(!showForm())">
        {{ showForm() ? 'Close form' : 'Add MCP server' }}
      </button>
    </app-page-header>

    <div class="banner" [attr.data-mode]="backendMode()">
      {{ bannerText() }}
    </div>

    @if (showForm()) {
      <article class="card panel mb-4">
        <h2 class="panel-title">Add MCP server</h2>
        <form class="form-grid" [formGroup]="form" (ngSubmit)="addServer()">
          <label>
            <span class="muted tiny">Name</span>
            <input class="field" formControlName="name" placeholder="GitHub MCP" />
          </label>
          <label>
            <span class="muted tiny">Kind</span>
            <select class="field" formControlName="kind">
              <option value="GITHUB">GitHub</option>
              <option value="JENKINS">Jenkins</option>
              <option value="KUBERNETES">Kubernetes</option>
              <option value="CUSTOM">Custom</option>
            </select>
          </label>
          <label>
            <span class="muted tiny">Transport</span>
            <select class="field" formControlName="transportType">
              <option value="STREAMABLE_HTTP">STREAMABLE_HTTP</option>
              <option value="STDIO">STDIO</option>
            </select>
          </label>
          <label class="span-2">
            <span class="muted tiny">Endpoint or command</span>
            <input class="field" formControlName="endpointOrCommand" placeholder="https://mcp.example/v1" />
          </label>
          <div class="span-2 actions">
            <button class="btn btn-primary" type="submit" [disabled]="form.invalid || busy()">Save integration</button>
            <span class="muted tiny">Persisted in Java backend when connected; otherwise kept locally as fallback.</span>
          </div>
        </form>
      </article>
    }

    <section class="integrations-layout">
      <article class="card panel">
        <div class="stack">
          @for (item of integrations(); track item.id) {
            <button class="integration-row" type="button" (click)="selectedId.set(item.id)">
              <div>
                <div class="row-title">{{ item.name }}</div>
                <div class="muted tiny">{{ item.kind }} · {{ item.transport }}</div>
              </div>
              <div class="row-right">
                <app-status-badge [label]="item.status" [tone]="item.status" />
                <span class="muted tiny">{{ item.enabled ? 'Enabled' : 'Disabled' }}</span>
              </div>
            </button>
          }
        </div>
      </article>

      @if (selected(); as item) {
        <article class="card panel">
          <div class="detail-head">
            <div>
              <h2 class="panel-title">{{ item.name }}</h2>
              <p class="muted tiny">{{ item.endpoint }}</p>
            </div>
            <app-status-badge [label]="item.status" [tone]="item.status" />
          </div>

          <div class="meta-grid">
            <div>
              <div class="muted tiny">Last checked</div>
              <div>{{ item.lastCheckedAt }}</div>
            </div>
            <div>
              <div class="muted tiny">Tool source</div>
              <div>{{ item.dataMode || 'UNKNOWN' }}</div>
            </div>
            <div class="span-2">
              <div class="muted tiny">Last error</div>
              <div>{{ item.lastError || 'None' }}</div>
            </div>
          </div>

          <div class="actions mb">
            <button class="btn" type="button" [disabled]="busy()" (click)="toggleEnabled(item)">
              {{ item.enabled ? 'Disable' : 'Enable' }}
            </button>
            <button class="btn" type="button" [disabled]="busy()" (click)="testConnection(item)">Test connection</button>
            <button class="btn" type="button" [disabled]="busy()" (click)="discoverTools(item)">Discover tools</button>
            <button class="btn" type="button" [disabled]="busy() || !item.tools.length" (click)="executeReadOnlyProbe(item)">
              Execute read-only probe
            </button>
          </div>

          @if (actionMessage()) {
            <p class="test-message">{{ actionMessage() }}</p>
          }

          <h3 class="panel-title">Available tools</h3>
          <table class="table">
            <thead>
              <tr>
                <th>Tool</th>
                <th>Description</th>
                <th>Mode</th>
              </tr>
            </thead>
            <tbody>
              @for (tool of item.tools; track tool.name) {
                <tr>
                  <td>{{ tool.name }}</td>
                  <td>{{ tool.description }}</td>
                  <td>
                    <app-status-badge
                      [label]="tool.readOnly ? 'read-only' : 'mutating'"
                      [tone]="tool.readOnly ? 'ok' : 'warn'"
                    />
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </article>
      }
    </section>
  `,
  styles: [
    `
      .banner {
        margin-bottom: 0.9rem;
        border: 1px solid var(--border);
        border-radius: 12px;
        padding: 0.7rem 0.9rem;
        font-size: 0.84rem;
        color: var(--text-subtle);
        background: color-mix(in srgb, var(--bg-soft) 80%, transparent);
      }

      .banner[data-mode='live'] {
        color: #7decc0;
        border-color: rgba(56, 201, 146, 0.35);
      }

      .banner[data-mode='fallback'] {
        color: #f6c778;
        border-color: rgba(245, 166, 35, 0.35);
      }

      .panel {
        padding: 1rem;
      }

      .form-grid,
      .integrations-layout,
      .meta-grid {
        display: grid;
        gap: 0.8rem;
      }

      .form-grid {
        grid-template-columns: repeat(2, minmax(0, 1fr));
      }

      .integrations-layout {
        grid-template-columns: 0.9fr 1.3fr;
      }

      .meta-grid {
        grid-template-columns: repeat(2, minmax(0, 1fr));
        margin-bottom: 0.9rem;
      }

      label {
        display: grid;
        gap: 0.3rem;
      }

      .span-2 {
        grid-column: span 2;
      }

      .actions {
        display: flex;
        flex-wrap: wrap;
        gap: 0.5rem;
        align-items: center;
      }

      .mb {
        margin-bottom: 0.9rem;
      }

      .stack {
        display: grid;
        gap: 0.55rem;
      }

      .integration-row {
        display: flex;
        justify-content: space-between;
        gap: 0.75rem;
        width: 100%;
        text-align: left;
        border: 1px solid var(--border);
        border-radius: 12px;
        background: color-mix(in srgb, var(--bg-soft) 75%, transparent);
        color: inherit;
        padding: 0.8rem;
        cursor: pointer;
      }

      .integration-row:hover {
        border-color: color-mix(in srgb, var(--accent) 40%, var(--border));
      }

      .row-title {
        font-weight: 600;
      }

      .row-right {
        display: grid;
        justify-items: end;
        gap: 0.25rem;
      }

      .detail-head {
        display: flex;
        justify-content: space-between;
        gap: 1rem;
        margin-bottom: 0.85rem;
      }

      .test-message {
        margin: 0 0 0.9rem;
        font-size: 0.84rem;
        color: var(--text-subtle);
      }

      .tiny {
        font-size: 0.74rem;
      }

      @media (max-width: 980px) {
        .integrations-layout,
        .form-grid,
        .meta-grid {
          grid-template-columns: 1fr;
        }

        .span-2 {
          grid-column: auto;
        }
      }
    `,
  ],
})
export class IntegrationsPageComponent implements OnInit {
  private readonly api = inject(McpApiService);
  private readonly mock = inject(MockPlatformService);
  private readonly fb = inject(FormBuilder);

  readonly showForm = signal(false);
  readonly selectedId = signal('');
  readonly actionMessage = signal('');
  readonly busy = signal(false);
  readonly backendMode = signal<'live' | 'fallback' | 'loading'>('loading');
  readonly integrations = signal<IntegrationView[]>([]);

  readonly form = this.fb.nonNullable.group({
    name: ['', Validators.required],
    kind: this.fb.nonNullable.control<'GITHUB' | 'JENKINS' | 'KUBERNETES' | 'CUSTOM'>('CUSTOM'),
    transportType: this.fb.nonNullable.control<'STREAMABLE_HTTP' | 'STDIO'>('STREAMABLE_HTTP'),
    endpointOrCommand: ['', Validators.required],
  });

  readonly selected = computed(() =>
    this.integrations().find((item) => item.id === this.selectedId()),
  );

  readonly bannerText = computed(() => {
    switch (this.backendMode()) {
      case 'live':
        return 'Connected to Java MCP APIs. Live discovery/execution only succeeds against real MCP servers.';
      case 'fallback':
        return 'Backend unavailable — showing local Phase 2 mock integrations. Start the API to use real MCP management.';
      default:
        return 'Loading MCP integrations…';
    }
  });

  ngOnInit() {
    this.reload();
  }

  reload() {
    this.busy.set(true);
    this.api.listServers().subscribe((result) => {
      if (!result.ok) {
        this.backendMode.set('fallback');
        const fallback = this.mock.integrations().map((item) => ({
          ...item,
          dataMode: 'PHASE2_MOCK',
        }));
        this.integrations.set(fallback);
        this.selectedId.set(fallback[0]?.id || '');
        this.actionMessage.set(`Backend unavailable (${result.error}). Showing local mock integrations.`);
        this.busy.set(false);
        return;
      }

      const mapped = result.servers.map((server) => this.api.toIntegration(server));
      this.integrations.set(mapped);
      this.backendMode.set('live');
      this.selectedId.set(mapped[0]?.id || '');
      this.actionMessage.set(
        mapped.length
          ? 'Loaded MCP servers from Java backend.'
          : 'Backend reachable, but no MCP servers are registered yet.',
      );
      this.busy.set(false);
    });
  }

  addServer() {
    if (this.form.invalid) {
      return;
    }

    const value = this.form.getRawValue();
    this.busy.set(true);

    if (this.backendMode() !== 'live') {
      const local: IntegrationView = {
        id: `local-${Date.now()}`,
        name: value.name,
        kind:
          value.kind === 'GITHUB'
            ? 'GitHub'
            : value.kind === 'JENKINS'
              ? 'Jenkins'
              : value.kind === 'KUBERNETES'
                ? 'Kubernetes'
                : 'Custom',
        transport: value.transportType,
        endpoint: value.endpointOrCommand,
        status: 'disconnected',
        enabled: true,
        lastCheckedAt: 'just now',
        tools: [
          {
            name: 'health_check',
            description: 'Local fallback tool (not live MCP)',
            readOnly: true,
          },
        ],
        dataMode: 'PHASE2_MOCK',
      };
      this.integrations.update((items) => [local, ...items]);
      this.selectedId.set(local.id);
      this.showForm.set(false);
      this.form.reset({
        name: '',
        kind: 'CUSTOM',
        transportType: 'STREAMABLE_HTTP',
        endpointOrCommand: '',
      });
      this.actionMessage.set('Saved locally only (backend not live).');
      this.busy.set(false);
      return;
    }

    this.api.createServer(value).subscribe({
      next: (created) => {
        const mapped = this.api.toIntegration(created);
        this.integrations.update((items) => [mapped, ...items]);
        this.selectedId.set(mapped.id);
        this.showForm.set(false);
        this.form.reset({
          name: '',
          kind: 'CUSTOM',
          transportType: 'STREAMABLE_HTTP',
          endpointOrCommand: '',
        });
        this.actionMessage.set('MCP server registered in Java backend.');
        this.busy.set(false);
      },
      error: (err) => {
        this.actionMessage.set(`Create failed: ${err?.message || 'unknown error'}`);
        this.busy.set(false);
      },
    });
  }

  toggleEnabled(item: IntegrationView) {
    if (this.backendMode() !== 'live') {
      this.integrations.update((items) =>
        items.map((entry) => (entry.id === item.id ? { ...entry, enabled: !entry.enabled } : entry)),
      );
      return;
    }

    this.busy.set(true);
    this.api.updateServer(item.id, { enabled: !item.enabled }).subscribe({
      next: (updated) => {
        const mapped = this.api.toIntegration(updated);
        this.integrations.update((items) => items.map((entry) => (entry.id === item.id ? mapped : entry)));
        this.actionMessage.set(`${mapped.name} is now ${mapped.enabled ? 'enabled' : 'disabled'}.`);
        this.busy.set(false);
      },
      error: (err) => {
        this.actionMessage.set(`Update failed: ${err?.message || 'unknown error'}`);
        this.busy.set(false);
      },
    });
  }

  testConnection(item: IntegrationView) {
    if (this.backendMode() !== 'live') {
      this.actionMessage.set('Backend offline — cannot run a real MCP connection test.');
      return;
    }

    this.busy.set(true);
    this.api.testConnection(item.id).subscribe({
      next: (result) => {
        this.actionMessage.set(result.message);
        this.reload();
      },
      error: (err) => {
        this.actionMessage.set(`Connection test failed: ${err?.message || 'unknown error'}`);
        this.busy.set(false);
      },
    });
  }

  discoverTools(item: IntegrationView) {
    if (this.backendMode() !== 'live') {
      this.actionMessage.set('Backend offline — cannot run live MCP tool discovery.');
      return;
    }

    this.busy.set(true);
    this.api.discoverTools(item.id).subscribe({
      next: (result) => {
        this.actionMessage.set(result.message);
        this.reload();
      },
      error: (err) => {
        this.actionMessage.set(`Discovery failed: ${err?.message || 'unknown error'}`);
        this.busy.set(false);
      },
    });
  }

  executeReadOnlyProbe(item: IntegrationView) {
    if (this.backendMode() !== 'live') {
      this.actionMessage.set('Backend offline — cannot execute MCP tools.');
      return;
    }

    const tool = item.tools.find((entry) => entry.readOnly) || item.tools[0];
    if (!tool) {
      this.actionMessage.set('No tools available. Discover tools after a successful connection.');
      return;
    }

    if (!tool.readOnly) {
      this.actionMessage.set('Refusing to auto-run a mutating tool without explicit approval.');
      return;
    }

    if ((item.dataMode || '') === 'REFERENCE_CATALOG') {
      this.actionMessage.set(
        'Tools are still from the reference catalog. Run Discover tools against a live MCP server first.',
      );
      return;
    }

    this.busy.set(true);
    this.api.executeTool(item.id, tool.name, {}, false).subscribe({
      next: (result: any) => {
        this.actionMessage.set(
          `Execution ${result.status} for ${tool.name}` +
            (result.errorMessage ? ` — ${result.errorMessage}` : ''),
        );
        this.busy.set(false);
      },
      error: (err) => {
        this.actionMessage.set(`Execution failed: ${err?.message || 'unknown error'}`);
        this.busy.set(false);
      },
    });
  }
}
