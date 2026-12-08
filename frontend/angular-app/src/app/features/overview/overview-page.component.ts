import { Component } from '@angular/core';

@Component({
  selector: 'app-overview-page',
  standalone: true,
  template: `
    <section class="grid gap-4 md:grid-cols-2 xl:grid-cols-4 mb-6">
      @for (metric of metrics; track metric.title) {
        <article class="card p-4">
          <div class="text-xs text-slate-400 mb-2">{{ metric.title }}</div>
          <div class="text-2xl font-semibold mb-2">{{ metric.value }}</div>
          <div class="text-xs rounded-full px-2 py-1 inline-flex" [class]="metric.tone">{{ metric.delta }}</div>
        </article>
      }
    </section>

    <section class="grid gap-4 lg:grid-cols-3">
      <article class="card p-4 lg:col-span-2">
        <h2 class="text-base font-medium mb-4">Recent AI Activity</h2>
        <div class="space-y-3">
          @for (activity of activities; track activity.title) {
            <div class="border border-slate-800 rounded-xl p-3">
              <div class="flex justify-between mb-1">
                <div class="text-sm font-medium">{{ activity.title }}</div>
                <span class="text-xs text-slate-400">{{ activity.time }}</span>
              </div>
              <p class="text-sm text-slate-300">{{ activity.summary }}</p>
            </div>
          }
        </div>
      </article>

      <article class="card p-4">
        <h2 class="text-base font-medium mb-4">Integrations</h2>
        <div class="space-y-2">
          @for (integration of integrations; track integration.name) {
            <div class="flex items-center justify-between border border-slate-800 rounded-lg px-3 py-2">
              <span class="text-sm">{{ integration.name }}</span>
              <span class="text-xs rounded-full px-2 py-1" [class]="integration.statusClass">{{ integration.status }}</span>
            </div>
          }
        </div>
      </article>
    </section>
  `,
})
export class OverviewPageComponent {
  metrics = [
    { title: 'Infrastructure Health', value: '98.4%', delta: '+0.6% this week', tone: 'pill-ok' },
    { title: 'Active Deployments', value: '12', delta: '2 in progress', tone: 'pill-warn' },
    { title: 'Pipeline Success Rate', value: '94.1%', delta: '+1.9% this week', tone: 'pill-ok' },
    { title: 'Open Incidents', value: '3', delta: '1 high severity', tone: 'pill-danger' },
  ];

  activities = [
    { title: 'Deployment failure analysis', summary: 'AI identified missing config map in checkout-api release.', time: '2m ago' },
    { title: 'Kubernetes health scan', summary: '2 pods restarting in payments namespace; resource pressure likely.', time: '14m ago' },
    { title: 'Jenkins pipeline review', summary: 'Latest build slowed by integration test stage (+3m).', time: '38m ago' },
  ];

  integrations = [
    { name: 'GitHub MCP', status: 'Connected', statusClass: 'pill-ok' },
    { name: 'Jenkins MCP', status: 'Connected', statusClass: 'pill-ok' },
    { name: 'Kubernetes MCP', status: 'Warning', statusClass: 'pill-warn' },
  ];
}
