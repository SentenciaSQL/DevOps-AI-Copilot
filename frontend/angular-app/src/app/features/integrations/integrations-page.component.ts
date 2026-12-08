import { Component, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MockPlatformService } from '../../core/services/mock-platform.service';
import { McpIntegration } from '../../core/models/platform.models';
import { PageHeaderComponent } from '../../shared/components/page-header.component';
import { StatusBadgeComponent } from '../../shared/components/status-badge.component';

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
              <option>GitHub</option>
              <option>Jenkins</option>
              <option>Kubernetes</option>
              <option>Custom</option>
            </select>
          </label>
          <label>
            <span class="muted tiny">Transport</span>
            <select class="field" formControlName="transport">
              <option value="STREAMABLE_HTTP">STREAMABLE_HTTP</option>
              <option value="STDIO">STDIO</option>
            </select>
          </label>
          <label class="span-2">
            <span class="muted tiny">Endpoint or command</span>
            <input class="field" formControlName="endpoint" placeholder="https://mcp.example/v1" />
          </label>
          <div class="span-2 actions">
            <button class="btn btn-primary" type="submit" [disabled]="form.invalid">Save integration</button>
            <span class="muted tiny">Configuration is stored in UI state for Phase 2 (not persisted yet).</span>
          </div>
        </form>
      </article>
    }

    <section class="integrations-layout">
      <article class="card panel">
        <div class="stack">
          @for (item of data.integrations(); track item.id) {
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
              <div class="muted tiny">Enabled</div>
              <div>{{ item.enabled ? 'Yes' : 'No' }}</div>
            </div>
            <div class="span-2">
              <div class="muted tiny">Last error</div>
              <div>{{ item.lastError || 'None' }}</div>
            </div>
          </div>

          <div class="actions mb">
            <button class="btn" type="button" (click)="toggleEnabled(item)">
              {{ item.enabled ? 'Disable' : 'Enable' }}
            </button>
            <button class="btn" type="button" (click)="testConnection(item)">Test connection</button>
            <button class="btn" type="button" (click)="discoverTools(item)">Discover tools</button>
          </div>

          @if (testMessage()) {
            <p class="test-message">{{ testMessage() }}</p>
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
export class IntegrationsPageComponent {
  readonly data = inject(MockPlatformService);
  private readonly fb = inject(FormBuilder);

  readonly showForm = signal(false);
  readonly selectedId = signal('mcp-github');
  readonly testMessage = signal('');

  readonly form = this.fb.nonNullable.group({
    name: ['', Validators.required],
    kind: this.fb.nonNullable.control<'GitHub' | 'Jenkins' | 'Kubernetes' | 'Custom'>('Custom'),
    transport: this.fb.nonNullable.control<'STREAMABLE_HTTP' | 'STDIO'>('STREAMABLE_HTTP'),
    endpoint: ['', Validators.required],
  });

  readonly selected = computed(() =>
    this.data.integrations().find((item) => item.id === this.selectedId()),
  );

  addServer() {
    if (this.form.invalid) {
      return;
    }

    const value = this.form.getRawValue();
    const integration: McpIntegration = {
      id: `mcp-${Date.now()}`,
      name: value.name,
      kind: value.kind,
      transport: value.transport,
      endpoint: value.endpoint,
      status: 'connected',
      enabled: true,
      lastCheckedAt: 'just now',
      tools: [
        {
          name: 'health_check',
          description: 'Basic connectivity probe for the registered MCP server',
          readOnly: true,
        },
      ],
    };

    this.data.addIntegration(integration);
    this.selectedId.set(integration.id);
    this.form.reset({
      name: '',
      kind: 'Custom',
      transport: 'STREAMABLE_HTTP',
      endpoint: '',
    });
    this.showForm.set(false);
    this.testMessage.set('Integration added to local UI state (simulated).');
  }

  toggleEnabled(item: McpIntegration) {
    this.data.updateIntegration(item.id, { enabled: !item.enabled });
  }

  testConnection(item: McpIntegration) {
    this.data.updateIntegration(item.id, {
      status: item.status === 'error' ? 'connected' : item.status,
      lastCheckedAt: 'just now',
    });
    this.testMessage.set(`Connection test for ${item.name} succeeded (simulated).`);
  }

  discoverTools(item: McpIntegration) {
    this.testMessage.set(
      `Discovered ${item.tools.length} tools for ${item.name}. Live MCP discovery arrives in Phase 3.`,
    );
  }
}
