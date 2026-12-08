import { Component, signal } from '@angular/core';
import { NgIf } from '@angular/common';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

interface NavItem {
  label: string;
  path: string;
}

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive, NgIf],
  template: `
    <div class="min-h-screen grid" [style.gridTemplateColumns]="sidebarCollapsed() ? '88px 1fr' : '260px 1fr'">
      <aside class="border-r border-slate-800/80 bg-[#0b111d] transition-all duration-200 p-4">
        <button class="mb-5 text-xs text-slate-300 border border-slate-700 rounded-md px-2 py-1 hover:bg-slate-800/60" (click)="toggleSidebar()">
          {{ sidebarCollapsed() ? 'Expand' : 'Collapse' }}
        </button>

        <div class="text-[11px] uppercase tracking-widest text-slate-500 mb-3" *ngIf="!sidebarCollapsed()">DevOps AI Copilot</div>

        <nav class="space-y-1">
          @for (item of navItems; track item.path) {
            <a
              [routerLink]="item.path"
              routerLinkActive="bg-slate-800/80 text-white"
              class="block rounded-lg px-3 py-2 text-sm text-slate-300 hover:bg-slate-800/50"
            >
              {{ sidebarCollapsed() ? item.label.charAt(0) : item.label }}
            </a>
          }
        </nav>
      </aside>

      <main class="p-5 md:p-7">
        <header class="card px-4 py-3 mb-6 flex flex-wrap items-center gap-3 justify-between">
          <div class="flex items-center gap-3">
            <select class="bg-slate-900/90 border border-slate-700 text-sm rounded-md px-2 py-1.5">
              <option>payments-platform</option>
              <option>customer-portal</option>
            </select>
            <select class="bg-slate-900/90 border border-slate-700 text-sm rounded-md px-2 py-1.5">
              <option>Development</option>
              <option>Staging</option>
              <option>Production</option>
            </select>
          </div>

          <div class="flex items-center gap-3">
            <input placeholder="Search pipelines, services, incidents" class="w-72 max-w-full bg-slate-900/90 border border-slate-700 rounded-md px-3 py-1.5 text-sm" />
            <button class="text-xs border border-slate-700 px-2 py-1 rounded-md">Notifications</button>
            <button class="text-xs border border-slate-700 px-2 py-1 rounded-md">JS</button>
          </div>
        </header>

        <router-outlet />
      </main>
    </div>
  `,
})
export class AppComponent {
  sidebarCollapsed = signal(false);

  navItems: NavItem[] = [
    { label: 'Overview', path: '/overview' },
    { label: 'AI Copilot', path: '/ai-copilot' },
    { label: 'Infrastructure', path: '/infrastructure' },
    { label: 'Pipelines', path: '/pipelines' },
    { label: 'Incidents', path: '/incidents' },
    { label: 'MCP Integrations', path: '/integrations' },
    { label: 'Execution History', path: '/history' },
    { label: 'Settings', path: '/settings' },
  ];

  toggleSidebar() {
    this.sidebarCollapsed.update((v) => !v);
  }
}
