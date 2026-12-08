import { Component, computed, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import {
  LucideActivity,
  LucideBell,
  LucideBoxes,
  LucideBot,
  LucideBuilding2,
  LucideChevronLeft,
  LucideChevronRight,
  LucideGitBranch,
  LucideHistory,
  LucideLayoutDashboard,
  LucidePlug,
  LucideRocket,
  LucideSearch,
  LucideSettings,
  LucideStore,
  LucideChartColumn,
  LucideTriangleAlert,
  LucideWorkflow,
} from '@lucide/angular';
import { toSignal } from '@angular/core/rxjs-interop';
import { filter, map, startWith } from 'rxjs';
import { WorkspaceStateService } from './core/state/workspace-state.service';
import { EnvironmentName } from './core/models/platform.models';
import { AuthService } from './core/services/auth.service';

interface NavItem {
  label: string;
  path: string;
  key:
    | 'overview'
    | 'onboarding'
    | 'copilot'
    | 'infra'
    | 'pipelines'
    | 'incidents'
    | 'integrations'
    | 'marketplace'
    | 'history'
    | 'observability'
    | 'analytics'
    | 'automations'
    | 'organization'
    | 'settings';
}

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [
    RouterOutlet,
    RouterLink,
    RouterLinkActive,
    FormsModule,
    LucideActivity,
    LucideBell,
    LucideBoxes,
    LucideBot,
    LucideBuilding2,
    LucideChevronLeft,
    LucideChevronRight,
    LucideGitBranch,
    LucideHistory,
    LucideLayoutDashboard,
    LucidePlug,
    LucideRocket,
    LucideSearch,
    LucideSettings,
    LucideStore,
    LucideChartColumn,
    LucideTriangleAlert,
    LucideWorkflow,
  ],
  template: `
    @if (isLogin()) {
      <router-outlet />
    } @else {
    <div class="shell" [class.shell-collapsed]="workspace.sidebarCollapsed()">
      <aside class="sidebar">
        <div class="brand-row">
          @if (!workspace.sidebarCollapsed()) {
            <div>
              <div class="brand-mark">DevOps AI</div>
              <div class="brand-sub">Copilot</div>
            </div>
          } @else {
            <div class="brand-mark">DA</div>
          }
          <button
            class="btn icon-btn"
            type="button"
            (click)="workspace.toggleSidebar()"
            [attr.aria-label]="workspace.sidebarCollapsed() ? 'Expand sidebar' : 'Collapse sidebar'"
          >
            @if (workspace.sidebarCollapsed()) {
              <svg lucideChevronRight [size]="16"></svg>
            } @else {
              <svg lucideChevronLeft [size]="16"></svg>
            }
          </button>
        </div>

        <nav class="nav-list">
          @for (item of navItems; track item.path) {
            <a
              class="nav-link"
              [routerLink]="item.path"
              routerLinkActive="active"
              [title]="item.label"
            >
              @switch (item.key) {
                @case ('overview') { <svg lucideLayoutDashboard [size]="17"></svg> }
                @case ('onboarding') { <svg lucideRocket [size]="17"></svg> }
                @case ('copilot') { <svg lucideBot [size]="17"></svg> }
                @case ('infra') { <svg lucideBoxes [size]="17"></svg> }
                @case ('pipelines') { <svg lucideGitBranch [size]="17"></svg> }
                @case ('incidents') { <svg lucideTriangleAlert [size]="17"></svg> }
                @case ('integrations') { <svg lucidePlug [size]="17"></svg> }
                @case ('marketplace') { <svg lucideStore [size]="17"></svg> }
                @case ('history') { <svg lucideHistory [size]="17"></svg> }
                @case ('observability') { <svg lucideActivity [size]="17"></svg> }
                @case ('analytics') { <svg lucideChartColumn [size]="17"></svg> }
                @case ('automations') { <svg lucideWorkflow [size]="17"></svg> }
                @case ('organization') { <svg lucideBuilding2 [size]="17"></svg> }
                @case ('settings') { <svg lucideSettings [size]="17"></svg> }
              }
              @if (!workspace.sidebarCollapsed()) {
                <span>{{ item.label }}</span>
              }
            </a>
          }
        </nav>

        @if (!workspace.sidebarCollapsed()) {
          <div class="sidebar-footnote muted">
            Phases 6–8 · secured operator console
          </div>
        }
      </aside>

      <div class="content">
        <header class="topbar card">
          <div class="topbar-left">
            <select
              class="field compact"
              [ngModel]="workspace.selectedProjectId()"
              (ngModelChange)="workspace.setProject($event)"
            >
              @for (project of workspace.projects(); track project.id) {
                <option [value]="project.id">{{ project.name }}</option>
              }
            </select>

            <select
              class="field compact"
              [ngModel]="workspace.selectedEnvironment()"
              (ngModelChange)="onEnvironmentChange($event)"
            >
              @for (env of workspace.environments(); track env) {
                <option [value]="env">{{ env }}</option>
              }
            </select>
          </div>

          <div class="topbar-right">
            <label class="search-wrap">
              <svg lucideSearch [size]="15"></svg>
              <input
                class="field search"
                placeholder="Search pipelines, services, incidents"
                [ngModel]="workspace.searchQuery()"
                (ngModelChange)="workspace.searchQuery.set($event)"
              />
            </label>

            <button class="btn" type="button">
              <svg lucideBell [size]="15"></svg>
              <span>{{ workspace.notificationCount() }}</span>
            </button>

            <div class="profile-chip">
              <div class="avatar">{{ initials() }}</div>
              @if (!workspace.sidebarCollapsed()) {
                <div>
                  <div class="profile-name">{{ auth.currentUser()?.displayName || 'Operator' }}</div>
                  <div class="muted profile-role">{{ auth.currentUser()?.role || 'VIEWER' }}</div>
                </div>
              }
              <button class="btn" type="button" (click)="auth.logout()">Logout</button>
            </div>
          </div>
        </header>

        <div class="context-strip muted">
          Project <strong>{{ workspace.selectedProjectName() }}</strong>
          · Environment <strong>{{ workspace.selectedEnvironment() }}</strong>
          · Provider <strong>{{ providerLabel() }}</strong>
        </div>

        <router-outlet />
      </div>
    </div>
    }
  `,
  styles: [
    `
      .shell {
        min-height: 100vh;
        display: grid;
        grid-template-columns: 260px 1fr;
      }

      .shell-collapsed {
        grid-template-columns: 88px 1fr;
      }

      .sidebar {
        border-right: 1px solid var(--border);
        background: color-mix(in srgb, var(--bg-elevated) 92%, black 8%);
        padding: 1rem 0.85rem;
        display: flex;
        flex-direction: column;
        gap: 1rem;
        position: sticky;
        top: 0;
        height: 100vh;
      }

      .brand-row {
        display: flex;
        align-items: center;
        justify-content: space-between;
        gap: 0.5rem;
        padding: 0.25rem 0.35rem 0.5rem;
      }

      .brand-mark {
        font-size: 1rem;
        font-weight: 700;
        letter-spacing: -0.02em;
      }

      .brand-sub {
        font-size: 0.78rem;
        color: var(--text-subtle);
      }

      .nav-list {
        display: grid;
        gap: 0.25rem;
      }

      .sidebar-footnote {
        margin-top: auto;
        font-size: 0.72rem;
        padding: 0.5rem;
        line-height: 1.4;
      }

      .content {
        padding: 1.1rem 1.25rem 1.75rem;
      }

      .topbar {
        display: flex;
        flex-wrap: wrap;
        gap: 0.85rem;
        justify-content: space-between;
        align-items: center;
        padding: 0.75rem 0.9rem;
        margin-bottom: 0.75rem;
      }

      .topbar-left,
      .topbar-right {
        display: flex;
        flex-wrap: wrap;
        gap: 0.6rem;
        align-items: center;
      }

      .field.compact {
        width: auto;
        min-width: 150px;
        padding-block: 0.45rem;
      }

      .search-wrap {
        display: flex;
        align-items: center;
        gap: 0.45rem;
        border: 1px solid var(--border);
        border-radius: 10px;
        padding: 0 0.7rem;
        background: color-mix(in srgb, var(--bg-elevated) 88%, black 12%);
        min-width: min(320px, 70vw);
      }

      .search-wrap .search {
        border: 0;
        background: transparent;
        box-shadow: none;
        padding-left: 0;
      }

      .icon-btn {
        padding: 0.35rem;
      }

      .profile-chip {
        display: flex;
        align-items: center;
        gap: 0.55rem;
        border: 1px solid var(--border);
        border-radius: 999px;
        padding: 0.25rem 0.55rem 0.25rem 0.25rem;
      }

      .avatar {
        width: 28px;
        height: 28px;
        border-radius: 999px;
        display: grid;
        place-items: center;
        background: var(--accent-soft);
        color: var(--accent);
        font-size: 0.72rem;
        font-weight: 700;
      }

      .profile-name {
        font-size: 0.78rem;
        font-weight: 600;
      }

      .profile-role {
        font-size: 0.68rem;
      }

      .context-strip {
        margin-bottom: 1rem;
        font-size: 0.78rem;
      }

      .context-strip strong {
        color: var(--text-main);
        font-weight: 600;
      }

      @media (max-width: 900px) {
        .shell,
        .shell-collapsed {
          grid-template-columns: 1fr;
        }

        .sidebar {
          position: relative;
          height: auto;
        }
      }
    `,
  ],
})
export class AppComponent {
  readonly workspace = inject(WorkspaceStateService);
  readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  private readonly url = toSignal(
    this.router.events.pipe(
      filter((event): event is NavigationEnd => event instanceof NavigationEnd),
      map((event) => event.urlAfterRedirects),
      startWith(this.router.url),
    ),
    { initialValue: this.router.url },
  );

  readonly isLogin = computed(() => (this.url() || '').startsWith('/login'));

  readonly navItems: NavItem[] = [
    { label: 'Overview', path: '/overview', key: 'overview' },
    { label: 'Onboarding', path: '/onboarding', key: 'onboarding' },
    { label: 'AI Copilot', path: '/ai-copilot', key: 'copilot' },
    { label: 'Infrastructure', path: '/infrastructure', key: 'infra' },
    { label: 'Pipelines', path: '/pipelines', key: 'pipelines' },
    { label: 'Incidents', path: '/incidents', key: 'incidents' },
    { label: 'MCP Integrations', path: '/integrations', key: 'integrations' },
    { label: 'Marketplace', path: '/marketplace', key: 'marketplace' },
    { label: 'Automations', path: '/automations', key: 'automations' },
    { label: 'Execution History', path: '/history', key: 'history' },
    { label: 'Observability', path: '/observability', key: 'observability' },
    { label: 'Analytics', path: '/analytics', key: 'analytics' },
    { label: 'Organization', path: '/organization', key: 'organization' },
    { label: 'Settings', path: '/settings', key: 'settings' },
  ];

  readonly providerLabel = computed(() => this.workspace.preferences().defaultProvider);
  readonly initials = computed(() => {
    const name = this.auth.currentUser()?.displayName || 'OP';
    return name
      .split(/\s+/)
      .map((part) => part[0] || '')
      .join('')
      .slice(0, 2)
      .toUpperCase();
  });

  onEnvironmentChange(value: string) {
    this.workspace.setEnvironment(value as EnvironmentName);
  }
}
