import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface AutomationRule {
  id: string;
  name: string;
  description?: string;
  enabled: boolean;
  triggerType: string;
  actionType: string;
  projectId?: string;
  mcpServerId?: string;
  mcpToolName?: string;
  requireApproval: boolean;
  triggerCondition?: Record<string, unknown>;
  actionConfig?: Record<string, unknown>;
  createdAt: string;
  updatedAt: string;
}

export interface AutomationRun {
  id: string;
  automationRuleId: string;
  status: string;
  resultSummary?: string;
  approvalId?: string;
  errorMessage?: string;
  startedAt: string;
  finishedAt?: string;
}

@Injectable({ providedIn: 'root' })
export class AutomationApiService {
  private readonly http = inject(HttpClient);
  private readonly base = '/api/v1/automations';

  list(): Observable<AutomationRule[]> {
    return this.http.get<AutomationRule[]>(this.base);
  }

  create(body: Record<string, unknown>): Observable<AutomationRule> {
    return this.http.post<AutomationRule>(this.base, body);
  }

  enable(id: string): Observable<AutomationRule> {
    return this.http.post<AutomationRule>(`${this.base}/${id}/enable`, {});
  }

  disable(id: string): Observable<AutomationRule> {
    return this.http.post<AutomationRule>(`${this.base}/${id}/disable`, {});
  }

  delete(id: string): Observable<void> {
    return this.http.delete<void>(`${this.base}/${id}`);
  }

  trigger(id: string, payload: Record<string, unknown> = {}): Observable<AutomationRun> {
    return this.http.post<AutomationRun>(`${this.base}/${id}/trigger`, { payload });
  }

  runs(ruleId?: string): Observable<AutomationRun[]> {
    const qs = ruleId ? `?ruleId=${ruleId}` : '';
    return this.http.get<AutomationRun[]>(`${this.base}/runs${qs}`);
  }
}
