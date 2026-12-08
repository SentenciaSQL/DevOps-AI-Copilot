import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface RcaRequest {
  title?: string;
  incidentSummary: string;
  affectedService?: string;
  environment?: string;
  projectId?: string;
  mcpServerId?: string;
  logsEvidence?: string;
  deploymentEvidence?: string;
  metricsEvidence?: string;
  provider?: string;
}

export interface RcaResponse {
  id: string;
  title: string;
  status: string;
  affectedService?: string;
  environment?: string;
  rootCauseSummary?: string;
  confirmedFindings: string[];
  hypotheses: string[];
  recommendations: string[];
  evidence: Array<{ kind: string; source: string; snippet: string; confirmed: boolean }>;
  promptTokens?: number;
  completionTokens?: number;
  estimatedCostUsd?: number;
  dataMode: string;
  createdAt: string;
}

@Injectable({ providedIn: 'root' })
export class RcaApiService {
  private readonly http = inject(HttpClient);

  investigate(request: RcaRequest): Observable<RcaResponse> {
    return this.http.post<RcaResponse>('/api/v1/rca/investigate', request);
  }

  list(): Observable<Array<{ id: string; title: string; status: string; affectedService?: string; createdAt: string }>> {
    return this.http.get<Array<{ id: string; title: string; status: string; affectedService?: string; createdAt: string }>>(
      '/api/v1/rca/investigations',
    );
  }

  analyzeDeployment(body: Record<string, unknown>): Observable<Record<string, unknown>> {
    return this.http.post<Record<string, unknown>>('/api/v1/rca/deployments/analyze', body);
  }
}
