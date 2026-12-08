import { Component, OnInit, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { WorkspaceStateService } from '../../core/state/workspace-state.service';
import { AiProvider, ThemeMode } from '../../core/models/platform.models';
import { PageHeaderComponent } from '../../shared/components/page-header.component';

@Component({
  selector: 'app-settings-page',
  standalone: true,
  imports: [ReactiveFormsModule, PageHeaderComponent],
  template: `
    <app-page-header
      title="Settings"
      subtitle="Configure AI providers, preferences, theme, and project defaults."
    />

    <section class="settings-grid">
      <article class="card panel">
        <h2 class="panel-title">AI provider</h2>
        <form class="stack" [formGroup]="aiForm" (ngSubmit)="saveAi()">
          <label>
            <span class="muted tiny">Default provider</span>
            <select class="field" formControlName="provider">
              <option value="openai">OpenAI</option>
              <option value="anthropic">Anthropic Claude</option>
              <option value="ollama">Ollama (local)</option>
            </select>
          </label>
          <label>
            <span class="muted tiny">API key reference</span>
            <input
              class="field"
              formControlName="apiKeyRef"
              type="password"
              placeholder="Stored as secret reference, never hardcoded"
            />
          </label>
          <p class="muted tiny">
            Keys are referenced by name only in Phase 2. Secure secret storage is owned by the Java backend.
          </p>
          <button class="btn btn-primary" type="submit">Save provider settings</button>
          @if (aiSaved) {
            <p class="ok tiny">Provider preferences updated in workspace state.</p>
          }
        </form>
      </article>

      <article class="card panel">
        <h2 class="panel-title">User preferences</h2>
        <form class="stack" [formGroup]="prefsForm" (ngSubmit)="savePrefs()">
          <label>
            <span class="muted tiny">Theme</span>
            <select class="field" formControlName="theme">
              <option value="dark">Dark</option>
              <option value="light">Light</option>
            </select>
          </label>
          <label class="check-row">
            <input type="checkbox" formControlName="notificationsEnabled" />
            <span>Enable notifications</span>
          </label>
          <button class="btn btn-primary" type="submit">Save preferences</button>
          @if (prefsSaved) {
            <p class="ok tiny">Preferences saved.</p>
          }
        </form>
      </article>

      <article class="card panel">
        <h2 class="panel-title">Security</h2>
        <ul class="secure-list">
          <li>Read-only MCP tools can execute automatically when authorized.</li>
          <li>Mutating or production-impacting actions require explicit approval.</li>
          <li>The LLM cannot bypass backend authorization checks.</li>
          <li>Unrestricted shell execution from AI output is blocked.</li>
        </ul>
      </article>

      <article class="card panel">
        <h2 class="panel-title">Project configuration</h2>
        <form class="stack" [formGroup]="projectForm" (ngSubmit)="saveProject()">
          <label>
            <span class="muted tiny">Default project</span>
            <select class="field" formControlName="projectId">
              @for (project of workspace.projects(); track project.id) {
                <option [value]="project.id">{{ project.name }}</option>
              }
            </select>
          </label>
          <label>
            <span class="muted tiny">Default environment</span>
            <select class="field" formControlName="environment">
              @for (env of workspace.environments(); track env) {
                <option [value]="env">{{ env }}</option>
              }
            </select>
          </label>
          <button class="btn btn-primary" type="submit">Save project defaults</button>
          @if (projectSaved) {
            <p class="ok tiny">Project defaults updated.</p>
          }
        </form>
      </article>
    </section>
  `,
  styles: [
    `
      .settings-grid {
        display: grid;
        gap: 0.9rem;
        grid-template-columns: repeat(2, minmax(0, 1fr));
      }

      .panel {
        padding: 1rem;
      }

      .stack {
        display: grid;
        gap: 0.75rem;
      }

      label {
        display: grid;
        gap: 0.3rem;
      }

      .check-row {
        display: flex;
        align-items: center;
        gap: 0.55rem;
      }

      .secure-list {
        margin: 0;
        padding-left: 1.1rem;
        color: var(--text-subtle);
        display: grid;
        gap: 0.45rem;
        line-height: 1.45;
        font-size: 0.9rem;
      }

      .ok {
        color: #7decc0;
        margin: 0;
      }

      .tiny {
        font-size: 0.74rem;
      }

      @media (max-width: 900px) {
        .settings-grid {
          grid-template-columns: 1fr;
        }
      }
    `,
  ],
})
export class SettingsPageComponent implements OnInit {
  readonly workspace = inject(WorkspaceStateService);
  private readonly fb = inject(FormBuilder);

  aiSaved = false;
  prefsSaved = false;
  projectSaved = false;

  readonly aiForm = this.fb.nonNullable.group({
    provider: this.fb.nonNullable.control<AiProvider>('openai'),
    apiKeyRef: ['OPENAI_API_KEY', Validators.required],
  });

  readonly prefsForm = this.fb.nonNullable.group({
    theme: this.fb.nonNullable.control<ThemeMode>('dark'),
    notificationsEnabled: true,
  });

  readonly projectForm = this.fb.nonNullable.group({
    projectId: ['proj-1', Validators.required],
    environment: this.fb.nonNullable.control(this.workspace.selectedEnvironment()),
  });

  ngOnInit() {
    const prefs = this.workspace.preferences();
    this.aiForm.patchValue({ provider: prefs.defaultProvider });
    this.prefsForm.patchValue({
      theme: prefs.theme,
      notificationsEnabled: prefs.notificationsEnabled,
    });
    this.projectForm.patchValue({
      projectId: this.workspace.selectedProjectId(),
      environment: this.workspace.selectedEnvironment(),
    });
  }

  saveAi() {
    const provider = this.aiForm.controls.provider.value;
    this.workspace.setProvider(provider);
    this.aiSaved = true;
  }

  savePrefs() {
    const { theme, notificationsEnabled } = this.prefsForm.getRawValue();
    this.workspace.setTheme(theme);
    this.workspace.setNotificationsEnabled(notificationsEnabled);
    this.prefsSaved = true;
  }

  saveProject() {
    const { projectId, environment } = this.projectForm.getRawValue();
    this.workspace.setProject(projectId);
    this.workspace.setEnvironment(environment);
    this.projectSaved = true;
  }
}
