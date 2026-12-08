import { Component, computed, inject, signal } from '@angular/core';
import { MockPlatformService } from '../../core/services/mock-platform.service';
import {
  AnalysisResponse,
  IntelligenceApiService,
} from '../../core/services/intelligence-api.service';
import { WorkspaceStateService } from '../../core/state/workspace-state.service';
import { PageHeaderComponent } from '../../shared/components/page-header.component';
import { StatusBadgeComponent } from '../../shared/components/status-badge.component';

type InfraTab = 'pods' | 'deployments' | 'services' | 'nodes';

@Component({
  selector: 'app-infrastructure-page',
  standalone: true,
  imports: [PageHeaderComponent, StatusBadgeComponent],
  template: `
    <app-page-header
      title="Infrastructure"
      subtitle="Kubernetes clusters, workloads, and container health."
    >
      <button class="btn btn-primary" type="button" [disabled]="busy()" (click)="analyzeHealth()">
        Analyze cluster health
      </button>
    </app-page-header>

    @if (analysis(); as result) {
      <article class="card panel" style="margin-bottom: 0.9rem; padding: 1rem;">
        <h2 class="panel-title">Health analysis · {{ result.dataMode }}</h2>
        <p>{{ result.summary }}</p>
        <ul>
          @for (finding of result.findings; track finding) {
            <li>{{ finding }}</li>
          }
        </ul>
      </article>
    }

    <section class="infra-layout">
      <article class="card panel">
        <div class="cluster-head">
          <div>
            <h2 class="panel-title">{{ cluster().name }}</h2>
            <p class="muted tiny">
              {{ cluster().provider }} · {{ cluster().region }} · Kubernetes {{ cluster().version }}
            </p>
          </div>
          <app-status-badge [label]="cluster().status" [tone]="cluster().status" />
        </div>

        <div class="stat-row">
          <div class="stat"><span class="muted tiny">Nodes</span><strong>{{ cluster().nodes.length }}</strong></div>
          <div class="stat"><span class="muted tiny">Namespaces</span><strong>{{ cluster().namespaces.length }}</strong></div>
          <div class="stat"><span class="muted tiny">Pods</span><strong>{{ cluster().pods.length }}</strong></div>
          <div class="stat"><span class="muted tiny">Deployments</span><strong>{{ cluster().deployments.length }}</strong></div>
        </div>

        <div class="namespace-list">
          @for (ns of cluster().namespaces; track ns) {
            <button
              class="btn"
              type="button"
              [class.btn-primary]="selectedNamespace() === ns"
              (click)="selectedNamespace.set(ns)"
            >
              {{ ns }}
            </button>
          }
          <button
            class="btn"
            type="button"
            [class.btn-primary]="selectedNamespace() === 'all'"
            (click)="selectedNamespace.set('all')"
          >
            all
          </button>
        </div>
      </article>

      <article class="card panel">
        <div class="tabs">
          @for (tab of tabs; track tab) {
            <button class="btn" type="button" [class.btn-primary]="activeTab() === tab" (click)="activeTab.set(tab)">
              {{ tab }}
            </button>
          }
        </div>

        @if (activeTab() === 'pods') {
          <table class="table">
            <thead>
              <tr>
                <th>Pod</th>
                <th>Namespace</th>
                <th>Status</th>
                <th>Restarts</th>
                <th>CPU</th>
                <th>Memory</th>
                <th>Node</th>
              </tr>
            </thead>
            <tbody>
              @for (pod of filteredPods(); track pod.name) {
                <tr class="clickable" (click)="selectedPod.set(pod.name)">
                  <td>{{ pod.name }}</td>
                  <td>{{ pod.namespace }}</td>
                  <td><app-status-badge [label]="pod.status" [tone]="pod.status" /></td>
                  <td>{{ pod.restarts }}</td>
                  <td>{{ pod.cpu }}</td>
                  <td>{{ pod.memory }}</td>
                  <td>{{ pod.node }}</td>
                </tr>
              }
            </tbody>
          </table>
        }

        @if (activeTab() === 'deployments') {
          <table class="table">
            <thead>
              <tr>
                <th>Deployment</th>
                <th>Namespace</th>
                <th>Ready</th>
                <th>Up to date</th>
                <th>Available</th>
                <th>Status</th>
              </tr>
            </thead>
            <tbody>
              @for (dep of filteredDeployments(); track dep.name) {
                <tr>
                  <td>{{ dep.name }}</td>
                  <td>{{ dep.namespace }}</td>
                  <td>{{ dep.ready }}</td>
                  <td>{{ dep.upToDate }}</td>
                  <td>{{ dep.available }}</td>
                  <td><app-status-badge [label]="dep.status" [tone]="dep.status" /></td>
                </tr>
              }
            </tbody>
          </table>
        }

        @if (activeTab() === 'services') {
          <table class="table">
            <thead>
              <tr>
                <th>Service</th>
                <th>Namespace</th>
                <th>Type</th>
                <th>Cluster IP</th>
                <th>Ports</th>
              </tr>
            </thead>
            <tbody>
              @for (svc of filteredServices(); track svc.name) {
                <tr>
                  <td>{{ svc.name }}</td>
                  <td>{{ svc.namespace }}</td>
                  <td>{{ svc.type }}</td>
                  <td>{{ svc.clusterIp }}</td>
                  <td>{{ svc.ports }}</td>
                </tr>
              }
            </tbody>
          </table>
        }

        @if (activeTab() === 'nodes') {
          <table class="table">
            <thead>
              <tr>
                <th>Node</th>
                <th>Status</th>
                <th>Roles</th>
                <th>Version</th>
                <th>CPU</th>
                <th>Memory</th>
              </tr>
            </thead>
            <tbody>
              @for (node of cluster().nodes; track node.name) {
                <tr>
                  <td>{{ node.name }}</td>
                  <td><app-status-badge [label]="node.status" [tone]="node.status" /></td>
                  <td>{{ node.roles }}</td>
                  <td>{{ node.version }}</td>
                  <td>{{ node.cpu }}</td>
                  <td>{{ node.memory }}</td>
                </tr>
              }
            </tbody>
          </table>
        }
      </article>

      <article class="card panel details">
        <h2 class="panel-title">Details</h2>
        @if (selectedPodDetails(); as pod) {
          <div class="stack">
            <div><span class="muted tiny">Pod</span><div class="value">{{ pod.name }}</div></div>
            <div><span class="muted tiny">Namespace</span><div class="value">{{ pod.namespace }}</div></div>
            <div><span class="muted tiny">Status</span><div><app-status-badge [label]="pod.status" [tone]="pod.status" /></div></div>
            <div><span class="muted tiny">Restarts</span><div class="value">{{ pod.restarts }}</div></div>
            <div><span class="muted tiny">Node</span><div class="value">{{ pod.node }}</div></div>
            <div><span class="muted tiny">Age</span><div class="value">{{ pod.age }}</div></div>
            <p class="muted tiny">
              Container status and events are simulated for Phase 2. Live kube MCP data arrives in Phase 3.
            </p>
          </div>
        } @else {
          <p class="muted">Select a pod to inspect detailed status.</p>
        }
      </article>
    </section>
  `,
  styles: [
    `
      .infra-layout {
        display: grid;
        gap: 0.9rem;
        grid-template-columns: 1.4fr 0.8fr;
      }

      .panel {
        padding: 1rem;
      }

      .cluster-head {
        display: flex;
        justify-content: space-between;
        gap: 1rem;
        margin-bottom: 0.85rem;
      }

      .stat-row {
        display: grid;
        grid-template-columns: repeat(4, minmax(0, 1fr));
        gap: 0.55rem;
        margin-bottom: 0.85rem;
      }

      .stat {
        border: 1px solid var(--border);
        border-radius: 12px;
        padding: 0.65rem 0.7rem;
        display: grid;
        gap: 0.2rem;
      }

      .namespace-list,
      .tabs {
        display: flex;
        flex-wrap: wrap;
        gap: 0.4rem;
        margin-bottom: 0.8rem;
      }

      .clickable {
        cursor: pointer;
      }

      .clickable:hover {
        background: color-mix(in srgb, var(--accent-soft) 55%, transparent);
      }

      .details {
        grid-column: 2;
        grid-row: 1 / span 2;
      }

      .stack {
        display: grid;
        gap: 0.75rem;
      }

      .value {
        font-weight: 600;
        margin-top: 0.15rem;
      }

      .tiny {
        font-size: 0.74rem;
      }

      @media (max-width: 1100px) {
        .infra-layout {
          grid-template-columns: 1fr;
        }

        .details {
          grid-column: auto;
          grid-row: auto;
        }

        .stat-row {
          grid-template-columns: repeat(2, minmax(0, 1fr));
        }
      }
    `,
  ],
})
export class InfrastructurePageComponent {
  private readonly data = inject(MockPlatformService);
  private readonly intelligence = inject(IntelligenceApiService);
  private readonly workspace = inject(WorkspaceStateService);

  readonly cluster = this.data.cluster;
  readonly tabs: InfraTab[] = ['pods', 'deployments', 'services', 'nodes'];
  readonly activeTab = signal<InfraTab>('pods');
  readonly selectedNamespace = signal('all');
  readonly selectedPod = signal('checkout-api-7d8f9c');
  readonly busy = signal(false);
  readonly analysis = signal<AnalysisResponse | null>(null);

  analyzeHealth() {
    this.busy.set(true);
    const evidence = this.cluster()
      .pods.map((pod) => `${pod.name} status=${pod.status} restarts=${pod.restarts} memory=${pod.memory}`)
      .join('\n');
    this.intelligence
      .analyzeKubernetes({
        serviceName: this.cluster().name,
        environment: this.workspace.selectedEnvironment(),
        rawEvidence: evidence,
      })
      .subscribe((result) => {
        this.busy.set(false);
        this.analysis.set(result);
      });
  }

  readonly filteredPods = computed(() => {
    const ns = this.selectedNamespace();
    return this.cluster().pods.filter((pod) => ns === 'all' || pod.namespace === ns);
  });

  readonly filteredDeployments = computed(() => {
    const ns = this.selectedNamespace();
    return this.cluster().deployments.filter((dep) => ns === 'all' || dep.namespace === ns);
  });

  readonly filteredServices = computed(() => {
    const ns = this.selectedNamespace();
    return this.cluster().services.filter((svc) => ns === 'all' || svc.namespace === ns);
  });

  readonly selectedPodDetails = computed(() =>
    this.cluster().pods.find((pod) => pod.name === this.selectedPod()),
  );
}
