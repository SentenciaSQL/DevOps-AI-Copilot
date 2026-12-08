import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';

@Component({
  selector: 'app-login-page',
  standalone: true,
  imports: [FormsModule],
  template: `
    <div class="login-shell">
      <form class="login-card" (ngSubmit)="submit()">
        <div class="brand">DevOps AI Copilot</div>
        <p class="sub">Sign in to operate MCP, AI, and approvals securely.</p>

        <label>
          Email
          <input [(ngModel)]="email" name="email" type="email" required autocomplete="username" />
        </label>
        <label>
          Password
          <input [(ngModel)]="password" name="password" type="password" required autocomplete="current-password" />
        </label>

        @if (mode() === 'register') {
          <label>
            Display name
            <input [(ngModel)]="displayName" name="displayName" />
          </label>
          <label>
            Organization
            <input [(ngModel)]="organizationName" name="organizationName" />
          </label>
        }

        @if (error()) {
          <div class="error">{{ error() }}</div>
        }

        <button class="btn primary" type="submit" [disabled]="loading()">
          {{ loading() ? 'Please wait…' : mode() === 'login' ? 'Sign in' : 'Create account' }}
        </button>
        <button class="btn link" type="button" (click)="toggleMode()">
          {{ mode() === 'login' ? 'Need an account? Register' : 'Have an account? Sign in' }}
        </button>
        <p class="hint">Demo seed: admin&#64;devops.local / Admin123!</p>
      </form>
    </div>
  `,
  styles: `
    .login-shell {
      min-height: 100vh;
      display: grid;
      place-items: center;
      background:
        radial-gradient(circle at 20% 20%, rgba(61, 214, 198, 0.18), transparent 40%),
        radial-gradient(circle at 80% 0%, rgba(122, 162, 255, 0.2), transparent 35%),
        #0b1220;
      padding: 1.5rem;
    }
    .login-card {
      width: min(420px, 100%);
      display: grid;
      gap: 0.85rem;
      padding: 1.5rem;
      border: 1px solid rgba(255, 255, 255, 0.08);
      border-radius: 18px;
      background: rgba(15, 28, 46, 0.92);
      color: #e8eefc;
      box-shadow: 0 20px 60px rgba(0, 0, 0, 0.35);
    }
    .brand {
      font-family: Sora, sans-serif;
      font-size: 1.35rem;
      font-weight: 700;
    }
    .sub, .hint { color: #9db0d0; font-size: 0.9rem; margin: 0; }
    label { display: grid; gap: 0.35rem; font-size: 0.85rem; color: #c4d2ea; }
    input {
      border-radius: 10px;
      border: 1px solid rgba(255, 255, 255, 0.12);
      background: #0f1c2e;
      color: #fff;
      padding: 0.7rem 0.8rem;
    }
    .btn {
      border: 0;
      border-radius: 10px;
      padding: 0.75rem 1rem;
      cursor: pointer;
      font-weight: 600;
    }
    .btn.primary { background: #3dd6c6; color: #04201c; }
    .btn.link { background: transparent; color: #9db0d0; }
    .error {
      background: rgba(255, 90, 90, 0.12);
      border: 1px solid rgba(255, 90, 90, 0.35);
      color: #ffb4b4;
      padding: 0.65rem 0.75rem;
      border-radius: 10px;
      font-size: 0.85rem;
    }
  `,
})
export class LoginPageComponent {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  email = 'admin@devops.local';
  password = 'Admin123!';
  displayName = 'Platform Admin';
  organizationName = 'DevOps Demo Org';
  readonly mode = signal<'login' | 'register'>('login');
  readonly loading = signal(false);
  readonly error = signal<string | null>(null);

  toggleMode(): void {
    this.mode.update((value) => (value === 'login' ? 'register' : 'login'));
    this.error.set(null);
  }

  submit(): void {
    this.loading.set(true);
    this.error.set(null);
    const request$ =
      this.mode() === 'login'
        ? this.auth.login(this.email, this.password)
        : this.auth.register({
            email: this.email,
            password: this.password,
            displayName: this.displayName,
            organizationName: this.organizationName,
          });

    request$.subscribe({
      next: () => {
        this.loading.set(false);
        void this.router.navigateByUrl('/overview');
      },
      error: (err) => {
        this.loading.set(false);
        this.error.set(err?.error?.message || err?.message || 'Authentication failed');
      },
    });
  }
}
