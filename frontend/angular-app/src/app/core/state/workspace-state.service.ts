import { Injectable, computed, signal } from '@angular/core';
import {
  AiProvider,
  EnvironmentName,
  ThemeMode,
  WorkspacePreferences,
} from '../models/platform.models';

@Injectable({ providedIn: 'root' })
export class WorkspaceStateService {
  readonly projects = signal([
    { id: 'proj-1', name: 'payments-platform' },
    { id: 'proj-2', name: 'customer-portal' },
  ]);

  readonly environments = signal<EnvironmentName[]>(['Development', 'Staging', 'Production']);

  readonly selectedProjectId = signal('proj-1');
  readonly selectedEnvironment = signal<EnvironmentName>('Production');
  readonly sidebarCollapsed = signal(false);
  readonly searchQuery = signal('');
  readonly notificationCount = signal(4);

  readonly preferences = signal<WorkspacePreferences>({
    theme: 'dark',
    defaultProvider: 'openai',
    notificationsEnabled: true,
    compactSidebar: false,
  });

  readonly selectedProjectName = computed(() => {
    const id = this.selectedProjectId();
    return this.projects().find((p) => p.id === id)?.name ?? 'unknown';
  });

  toggleSidebar() {
    this.sidebarCollapsed.update((value) => !value);
  }

  setProject(projectId: string) {
    this.selectedProjectId.set(projectId);
  }

  setEnvironment(environment: EnvironmentName) {
    this.selectedEnvironment.set(environment);
  }

  setTheme(theme: ThemeMode) {
    this.preferences.update((prefs) => ({ ...prefs, theme }));
    document.documentElement.dataset['theme'] = theme;
  }

  setProvider(provider: AiProvider) {
    this.preferences.update((prefs) => ({ ...prefs, defaultProvider: provider }));
  }

  setNotificationsEnabled(enabled: boolean) {
    this.preferences.update((prefs) => ({ ...prefs, notificationsEnabled: enabled }));
  }
}
