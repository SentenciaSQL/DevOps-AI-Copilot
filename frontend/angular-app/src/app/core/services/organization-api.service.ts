import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

@Injectable({ providedIn: 'root' })
export class OrganizationApiService {
  private readonly http = inject(HttpClient);

  organization(): Observable<Record<string, unknown>> {
    return this.http.get<Record<string, unknown>>('/api/v1/organization');
  }

  update(body: Record<string, unknown>): Observable<Record<string, unknown>> {
    return this.http.put<Record<string, unknown>>('/api/v1/organization', body);
  }

  members(): Observable<Array<Record<string, unknown>>> {
    return this.http.get<Array<Record<string, unknown>>>('/api/v1/organization/members');
  }

  invitations(): Observable<Array<Record<string, unknown>>> {
    return this.http.get<Array<Record<string, unknown>>>('/api/v1/organization/invitations');
  }

  invite(email: string, role: string): Observable<Record<string, unknown>> {
    return this.http.post<Record<string, unknown>>('/api/v1/organization/invitations', { email, role });
  }

  plans(): Observable<Array<Record<string, unknown>>> {
    return this.http.get<Array<Record<string, unknown>>>('/api/v1/billing/plans');
  }

  subscription(): Observable<Record<string, unknown>> {
    return this.http.get<Record<string, unknown>>('/api/v1/billing/subscription');
  }

  changePlan(planCode: string): Observable<Record<string, unknown>> {
    return this.http.post<Record<string, unknown>>('/api/v1/billing/subscription/change-plan', { planCode });
  }

  checkout(): Observable<Record<string, unknown>> {
    return this.http.post<Record<string, unknown>>('/api/v1/billing/stripe/checkout', {
      successUrl: window.location.origin + '/organization',
      cancelUrl: window.location.origin + '/organization',
    });
  }
}
