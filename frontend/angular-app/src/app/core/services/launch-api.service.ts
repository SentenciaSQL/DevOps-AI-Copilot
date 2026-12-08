import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface OnboardingStep {
  id: string;
  title: string;
  description: string;
  done: boolean;
  ctaPath: string;
}

export interface OnboardingStatus {
  completed: boolean;
  currentStep: string;
  steps: OnboardingStep[];
  firstProjectId: string | null;
  checklist: Record<string, boolean>;
}

export interface MarketplaceItem {
  kind: string;
  name: string;
  description: string;
  capabilities: string[];
  connectionStatus: string;
  configurationInstructions: string;
  availableTools: Array<{ id: string | null; name: string; description: string; readOnly: boolean; source: string }>;
  connectedServerId: string | null;
  dataMode: string;
}

export interface AutomationTemplate {
  id: string;
  code: string;
  name: string;
  description: string;
  category: string;
  triggerType: string;
  actionType: string;
  requireApproval: boolean;
}

export interface AnalyticsSummary {
  eventsLast7Days: number;
  aiEventsLast7Days: number;
  mcpEventsLast7Days: number;
  integrationEventsLast7Days: number;
  userActivityLast7Days: number;
  topEvents: Record<string, number>;
  operational: Record<string, unknown>;
}

@Injectable({ providedIn: 'root' })
export class LaunchApiService {
  private readonly http = inject(HttpClient);

  onboardingStatus(): Observable<OnboardingStatus> {
    return this.http.get<OnboardingStatus>('/api/v1/onboarding');
  }

  completeStep(stepId: string, payload: Record<string, unknown> = {}): Observable<OnboardingStatus> {
    return this.http.post<OnboardingStatus>('/api/v1/onboarding/steps', { stepId, payload });
  }

  createProject(name: string, description: string): Observable<{ id: string; name: string; slug: string }> {
    return this.http.post<{ id: string; name: string; slug: string }>('/api/v1/onboarding/projects', {
      name,
      description,
    });
  }

  marketplace(): Observable<MarketplaceItem[]> {
    return this.http.get<MarketplaceItem[]>('/api/v1/marketplace');
  }

  templates(): Observable<AutomationTemplate[]> {
    return this.http.get<AutomationTemplate[]>('/api/v1/automation-templates');
  }

  applyTemplate(code: string): Observable<unknown> {
    return this.http.post(`/api/v1/automation-templates/${code}/apply`, {});
  }

  analyticsSummary(): Observable<AnalyticsSummary> {
    return this.http.get<AnalyticsSummary>('/api/v1/analytics/summary');
  }

  track(eventName: string, category: string, properties: Record<string, unknown> = {}): Observable<unknown> {
    return this.http.post('/api/v1/analytics/events', { eventName, category, properties });
  }

  redisStatus(): Observable<Record<string, unknown>> {
    return this.http.get<Record<string, unknown>>('/api/v1/ops/redis');
  }
}
