import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { LaunchApiService, OnboardingStatus } from '../../core/services/launch-api.service';

@Component({
  selector: 'app-onboarding-page',
  standalone: true,
  imports: [FormsModule, RouterLink],
  template: `
    <section class="page">
      <header class="page-header">
        <div>
          <h1>Guided onboarding</h1>
          <p>Organization → project → integrations → first Copilot run. Steps stay honest about LIVE vs not connected.</p>
        </div>
        @if (status()?.completed) {
          <span class="pill done">Complete</span>
        } @else {
          <span class="pill">Current: {{ status()?.currentStep || '…' }}</span>
        }
      </header>

      <article class="panel">
        <h2>Create first project</h2>
        <div class="form-row">
          <input [(ngModel)]="projectName" name="projectName" placeholder="Project name" />
          <input [(ngModel)]="projectDescription" name="projectDescription" placeholder="Short description" />
          <button class="btn primary" type="button" (click)="createProject()">Create project</button>
        </div>
        @if (message()) { <p class="msg">{{ message() }}</p> }
      </article>

      <article class="panel">
        <h2>Checklist</h2>
        <div class="steps">
          @for (step of status()?.steps || []; track step.id) {
            <div class="step" [class.done]="step.done">
              <div>
                <strong>{{ step.title }}</strong>
                <div class="muted">{{ step.description }}</div>
              </div>
              <div class="actions">
                <a class="btn" [routerLink]="step.ctaPath">Open</a>
                @if (!step.done) {
                  <button class="btn primary" type="button" (click)="mark(step.id)">Mark done</button>
                }
              </div>
            </div>
          }
        </div>
        <button class="btn" type="button" (click)="finish()" [disabled]="!!status()?.completed">Finish onboarding</button>
      </article>
    </section>
  `,
  styles: `
    .page { display: grid; gap: 1rem; }
    .page-header { display: flex; justify-content: space-between; gap: 1rem; align-items: start; }
    h1 { margin: 0 0 0.35rem; font-family: Sora, sans-serif; }
    p, .muted { color: #9db0d0; margin: 0; }
    .panel { border: 1px solid rgba(255,255,255,0.08); border-radius: 16px; padding: 1rem; background: rgba(15,28,46,0.72); display: grid; gap: 0.85rem; }
    .form-row { display: flex; flex-wrap: wrap; gap: 0.6rem; }
    input { border-radius: 10px; border: 1px solid rgba(255,255,255,0.12); background: #0f1c2e; color: #fff; padding: 0.6rem 0.7rem; min-width: 180px; }
    .btn { border: 0; border-radius: 10px; padding: 0.55rem 0.8rem; cursor: pointer; font-weight: 600; background: #24344d; color: #e8eefc; text-decoration: none; display: inline-flex; align-items: center; }
    .btn.primary { background: #3dd6c6; color: #04201c; }
    .btn:disabled { opacity: 0.5; cursor: not-allowed; }
    .steps { display: grid; gap: 0.75rem; }
    .step { display: flex; justify-content: space-between; gap: 1rem; align-items: center; border-top: 1px solid rgba(255,255,255,0.06); padding-top: 0.75rem; }
    .step.done strong { color: #9fe7dc; }
    .actions { display: flex; gap: 0.4rem; flex-wrap: wrap; }
    .pill { border-radius: 999px; padding: 0.35rem 0.7rem; background: #24344d; font-size: 0.8rem; }
    .pill.done { background: rgba(61,214,198,0.2); color: #9fe7dc; }
    .msg { color: #9fe7dc; }
  `,
})
export class OnboardingPageComponent implements OnInit {
  private readonly api = inject(LaunchApiService);
  readonly status = signal<OnboardingStatus | null>(null);
  readonly message = signal('');
  projectName = 'platform-delivery';
  projectDescription = 'First project created during onboarding';

  ngOnInit() {
    this.reload();
  }

  reload() {
    this.api.onboardingStatus().subscribe({
      next: (s) => this.status.set(s),
      error: (err) => this.message.set(err?.error?.message || 'Failed to load onboarding'),
    });
  }

  createProject() {
    this.api.createProject(this.projectName, this.projectDescription).subscribe({
      next: (p) => {
        this.message.set(`Created project ${p.name}`);
        this.api.track('project_created', 'USER_ACTIVITY', { projectId: p.id }).subscribe();
        this.reload();
      },
      error: (err) => this.message.set(err?.error?.message || 'Project create failed'),
    });
  }

  mark(stepId: string) {
    this.api.completeStep(stepId).subscribe({
      next: (s) => {
        this.status.set(s);
        this.message.set(`Marked ${stepId} complete`);
      },
      error: (err) => this.message.set(err?.error?.message || 'Could not update step'),
    });
  }

  finish() {
    this.api.completeStep('complete').subscribe({
      next: (s) => {
        this.status.set(s);
        this.message.set('Onboarding marked complete');
      },
      error: (err) => this.message.set(err?.error?.message || 'Could not finish onboarding'),
    });
  }
}
