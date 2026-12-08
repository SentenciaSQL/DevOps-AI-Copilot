import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { JsonPipe } from '@angular/common';
import { OrganizationApiService } from '../../core/services/organization-api.service';

@Component({
  selector: 'app-organization-page',
  standalone: true,
  imports: [FormsModule, JsonPipe],
  template: `
    <section class="page">
      <header>
        <h1>Organization & Billing</h1>
        <p>Members, invitations, plan limits, and Stripe checkout scaffolding.</p>
      </header>

      <div class="grid">
        <article class="panel">
          <h2>Organization</h2>
          <label>Name <input [(ngModel)]="orgName" name="orgName" /></label>
          <button class="btn primary" type="button" (click)="saveOrg()">Save</button>
          <pre>{{ org() | json }}</pre>
        </article>

        <article class="panel">
          <h2>Members</h2>
          <pre>{{ members() | json }}</pre>
          <h3>Invite</h3>
          <label>Email <input [(ngModel)]="inviteEmail" name="inviteEmail" /></label>
          <label>Role
            <select [(ngModel)]="inviteRole" name="inviteRole">
              <option>VIEWER</option>
              <option>OPERATOR</option>
              <option>ADMIN</option>
            </select>
          </label>
          <button class="btn primary" type="button" (click)="invite()">Send invite</button>
          <pre>{{ invitations() | json }}</pre>
        </article>

        <article class="panel">
          <h2>Subscription</h2>
          <pre>{{ subscription() | json }}</pre>
          <div class="plans">
            @for (plan of plans(); track plan['code']) {
              <button class="btn" type="button" (click)="changePlan(String(plan['code']))">
                Switch to {{ plan['displayName'] }}
              </button>
            }
          </div>
          <button class="btn primary" type="button" (click)="checkout()">Stripe checkout scaffold</button>
          @if (message()) { <p class="msg">{{ message() }}</p> }
        </article>
      </div>
    </section>
  `,
  styles: `
    .page { display: grid; gap: 1rem; }
    h1 { margin: 0 0 0.35rem; font-family: Sora, sans-serif; }
    p { margin: 0; color: #9db0d0; }
    .grid { display: grid; gap: 1rem; grid-template-columns: repeat(auto-fit, minmax(280px, 1fr)); }
    .panel { border: 1px solid rgba(255,255,255,0.08); border-radius: 16px; padding: 1rem; background: rgba(15,28,46,0.72); display: grid; gap: 0.7rem; }
    label { display: grid; gap: 0.3rem; font-size: 0.85rem; }
    input, select { border-radius: 10px; border: 1px solid rgba(255,255,255,0.12); background: #0f1c2e; color: #fff; padding: 0.6rem 0.7rem; }
    .btn { border: 0; border-radius: 10px; padding: 0.55rem 0.8rem; cursor: pointer; font-weight: 600; background: #24344d; color: #e8eefc; }
    .btn.primary { background: #3dd6c6; color: #04201c; }
    .plans { display: flex; flex-wrap: wrap; gap: 0.4rem; }
    pre { white-space: pre-wrap; font-family: 'IBM Plex Mono', monospace; font-size: 0.78rem; }
    .msg { color: #9fe7dc; }
  `,
})
export class OrganizationPageComponent implements OnInit {
  private readonly api = inject(OrganizationApiService);
  readonly org = signal<Record<string, unknown> | null>(null);
  readonly members = signal<Array<Record<string, unknown>>>([]);
  readonly invitations = signal<Array<Record<string, unknown>>>([]);
  readonly plans = signal<Array<Record<string, unknown>>>([]);
  readonly subscription = signal<Record<string, unknown> | null>(null);
  readonly message = signal('');

  orgName = '';
  inviteEmail = '';
  inviteRole = 'VIEWER';

  ngOnInit(): void {
    this.reload();
  }

  reload(): void {
    this.api.organization().subscribe({
      next: (org) => {
        this.org.set(org);
        this.orgName = String(org['name'] || '');
      },
    });
    this.api.members().subscribe({ next: (items) => this.members.set(items) });
    this.api.invitations().subscribe({ next: (items) => this.invitations.set(items), error: () => this.invitations.set([]) });
    this.api.plans().subscribe({ next: (items) => this.plans.set(items) });
    this.api.subscription().subscribe({ next: (sub) => this.subscription.set(sub) });
  }

  saveOrg(): void {
    this.api.update({ name: this.orgName, settings: { timezone: 'UTC' } }).subscribe({
      next: () => {
        this.message.set('Organization updated');
        this.reload();
      },
      error: (err) => this.message.set(err?.error?.message || 'Update failed'),
    });
  }

  invite(): void {
    this.api.invite(this.inviteEmail, this.inviteRole).subscribe({
      next: () => {
        this.message.set('Invitation created');
        this.reload();
      },
      error: (err) => this.message.set(err?.error?.message || 'Invite failed'),
    });
  }

  changePlan(planCode: string): void {
    this.api.changePlan(planCode).subscribe({
      next: () => {
        this.message.set('Plan changed to ' + planCode);
        this.reload();
      },
      error: (err) => this.message.set(err?.error?.message || 'Plan change failed'),
    });
  }

  checkout(): void {
    this.api.checkout().subscribe({
      next: (result) => this.message.set(String(result['message'] || JSON.stringify(result))),
      error: (err) => this.message.set(err?.error?.message || 'Checkout failed'),
    });
  }

  String = String;
}
