import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { JsonPipe } from '@angular/common';
import {
  AutomationApiService,
  AutomationRule,
  AutomationRun,
} from '../../core/services/automation-api.service';
import { AutomationTemplate, LaunchApiService } from '../../core/services/launch-api.service';

@Component({
  selector: 'app-automations-page',
  standalone: true,
  imports: [FormsModule, JsonPipe],
  template: `
    <section class="page">
      <header class="page-header">
        <div>
          <h1>Automations</h1>
          <p>Configurable DevOps workflows with mandatory approval for mutating MCP actions.</p>
        </div>
      </header>

      <article class="panel">
        <h2>Templates</h2>
        <div class="list">
          @for (tpl of templates(); track tpl.code) {
            <div class="row">
              <div>
                <strong>{{ tpl.name }}</strong>
                <div class="muted">{{ tpl.category }} · {{ tpl.triggerType }} → {{ tpl.actionType }}</div>
                <div class="muted">{{ tpl.description }}</div>
              </div>
              <button class="btn primary" type="button" (click)="applyTemplate(tpl)">Apply</button>
            </div>
          }
        </div>
      </article>

      <article class="panel">
        <h2>Create rule</h2>
        <div class="form-grid">
          <label>Name <input [(ngModel)]="name" name="name" /></label>
          <label>Trigger
            <select [(ngModel)]="triggerType" name="triggerType">
              <option>JENKINS_PIPELINE_FAILED</option>
              <option>KUBERNETES_UNHEALTHY</option>
              <option>INFRA_ALERT_THRESHOLD</option>
              <option>MANUAL</option>
            </select>
          </label>
          <label>Action
            <select [(ngModel)]="actionType" name="actionType">
              <option>FETCH_LOGS_AND_ANALYZE</option>
              <option>INSPECT_PODS_AND_RECOMMEND</option>
              <option>CREATE_INCIDENT_AND_NOTIFY</option>
              <option>RUN_MCP_TOOL</option>
            </select>
          </label>
          <label>Description <input [(ngModel)]="description" name="description" /></label>
        </div>
        <button class="btn primary" type="button" (click)="create()">Create automation</button>
        @if (message()) { <p class="msg">{{ message() }}</p> }
      </article>

      <article class="panel">
        <h2>Rules</h2>
        <div class="list">
          @for (rule of rules(); track rule.id) {
            <div class="row">
              <div>
                <strong>{{ rule.name }}</strong>
                <div class="muted">{{ rule.triggerType }} → {{ rule.actionType }} · approval={{ rule.requireApproval }}</div>
              </div>
              <div class="actions">
                <button class="btn" type="button" (click)="toggle(rule)">{{ rule.enabled ? 'Disable' : 'Enable' }}</button>
                <button class="btn primary" type="button" (click)="run(rule)">Trigger</button>
                <button class="btn danger" type="button" (click)="remove(rule)">Delete</button>
              </div>
            </div>
          }
        </div>
      </article>

      <article class="panel">
        <h2>Recent runs</h2>
        <pre>{{ runs() | json }}</pre>
      </article>
    </section>
  `,
  styles: `
    .page { display: grid; gap: 1rem; }
    .page-header h1 { margin: 0 0 0.35rem; font-family: Sora, sans-serif; }
    p, .muted { color: #9db0d0; margin: 0; }
    .panel { border: 1px solid rgba(255,255,255,0.08); border-radius: 16px; padding: 1rem; background: rgba(15,28,46,0.72); }
    .form-grid { display: grid; gap: 0.75rem; grid-template-columns: repeat(auto-fit, minmax(180px, 1fr)); margin-bottom: 0.85rem; }
    label { display: grid; gap: 0.35rem; font-size: 0.85rem; }
    input, select { border-radius: 10px; border: 1px solid rgba(255,255,255,0.12); background: #0f1c2e; color: #fff; padding: 0.6rem 0.7rem; }
    .btn { border: 0; border-radius: 10px; padding: 0.55rem 0.8rem; cursor: pointer; font-weight: 600; background: #24344d; color: #e8eefc; }
    .btn.primary { background: #3dd6c6; color: #04201c; }
    .btn.danger { background: #7a2430; }
    .list { display: grid; gap: 0.75rem; }
    .row { display: flex; justify-content: space-between; gap: 1rem; align-items: center; border-top: 1px solid rgba(255,255,255,0.06); padding-top: 0.75rem; }
    .actions { display: flex; gap: 0.4rem; flex-wrap: wrap; }
    pre { white-space: pre-wrap; font-family: 'IBM Plex Mono', monospace; font-size: 0.8rem; }
    .msg { margin-top: 0.75rem; color: #9fe7dc; }
  `,
})
export class AutomationsPageComponent implements OnInit {
  private readonly api = inject(AutomationApiService);
  private readonly launchApi = inject(LaunchApiService);
  readonly rules = signal<AutomationRule[]>([]);
  readonly runs = signal<AutomationRun[]>([]);
  readonly templates = signal<AutomationTemplate[]>([]);
  readonly message = signal('');

  name = 'Failed pipeline notifier';
  description = 'Analyze Jenkins failures and notify the team';
  triggerType = 'JENKINS_PIPELINE_FAILED';
  actionType = 'FETCH_LOGS_AND_ANALYZE';

  ngOnInit(): void {
    this.reload();
  }

  reload(): void {
    this.api.list().subscribe({ next: (items) => this.rules.set(items), error: () => this.rules.set([]) });
    this.api.runs().subscribe({ next: (items) => this.runs.set(items), error: () => this.runs.set([]) });
    this.launchApi.templates().subscribe({
      next: (items) => this.templates.set(items),
      error: () => this.templates.set([]),
    });
  }

  applyTemplate(tpl: AutomationTemplate): void {
    this.launchApi.applyTemplate(tpl.code).subscribe({
      next: () => {
        this.message.set(`Applied template ${tpl.code}`);
        this.reload();
      },
      error: (err) => this.message.set(err?.error?.message || err?.message || 'Template apply failed'),
    });
  }

  create(): void {
    this.api
      .create({
        name: this.name,
        description: this.description,
        triggerType: this.triggerType,
        actionType: this.actionType,
        requireApproval: true,
        enabled: true,
        triggerCondition: { severity: 'high' },
        actionConfig: { notifyChannel: 'ops-team' },
      })
      .subscribe({
        next: () => {
          this.message.set('Automation created');
          this.reload();
        },
        error: (err) => this.message.set(err?.error?.message || err?.message || 'Create failed'),
      });
  }

  toggle(rule: AutomationRule): void {
    const req$ = rule.enabled ? this.api.disable(rule.id) : this.api.enable(rule.id);
    req$.subscribe({ next: () => this.reload() });
  }

  run(rule: AutomationRule): void {
    this.api.trigger(rule.id, { source: 'ui-manual' }).subscribe({
      next: (run) => {
        this.message.set(`Run ${run.status}: ${run.resultSummary || ''}`);
        this.reload();
      },
      error: (err) => this.message.set(err?.error?.message || err?.message || 'Trigger failed'),
    });
  }

  remove(rule: AutomationRule): void {
    this.api.delete(rule.id).subscribe({ next: () => this.reload() });
  }
}
