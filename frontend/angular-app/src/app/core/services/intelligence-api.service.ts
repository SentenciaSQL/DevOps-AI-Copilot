import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, catchError, of } from 'rxjs';

export interface AnalysisResponse {
  analysisType: string;
  summary: string;
  findings: string[];
  recommendations: string[];
  proposedActions: Array<{
    operationName: string;
    description: string;
    riskLevel: string;
    requiresApproval: boolean;
  }>;
  dataMode: string;
}

export interface ApprovalResponse {
  id: string;
  executionId?: string | null;
  mcpServerId?: string | null;
  operationName: string;
  description: string;
  riskLevel: string;
  status: string;
  requestJson?: string | null;
  createdAt?: string | null;
  decidedAt?: string | null;
}

@Injectable({ providedIn: 'root' })
export class IntelligenceApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/v1';

  analyzePipeline(payload: {
    serviceName?: string;
    environment?: string;
    rawEvidence?: string;
  }): Observable<AnalysisResponse | null> {
    return this.http
      .post<AnalysisResponse>(`${this.baseUrl}/intelligence/pipelines/analyze`, payload)
      .pipe(catchError(() => of(null)));
  }

  analyzeKubernetes(payload: {
    serviceName?: string;
    environment?: string;
    rawEvidence?: string;
  }): Observable<AnalysisResponse | null> {
    return this.http
      .post<AnalysisResponse>(`${this.baseUrl}/intelligence/kubernetes/health`, payload)
      .pipe(catchError(() => of(null)));
  }

  investigateLogs(payload: {
    serviceName?: string;
    environment?: string;
    rawEvidence?: string;
  }): Observable<AnalysisResponse | null> {
    return this.http
      .post<AnalysisResponse>(`${this.baseUrl}/intelligence/logs/investigate`, payload)
      .pipe(catchError(() => of(null)));
  }

  investigateIncident(payload: {
    serviceName?: string;
    environment?: string;
    rawEvidence?: string;
  }): Observable<AnalysisResponse | null> {
    return this.http
      .post<AnalysisResponse>(`${this.baseUrl}/intelligence/incidents/investigate`, payload)
      .pipe(catchError(() => of(null)));
  }

  listApprovals(status?: string): Observable<ApprovalResponse[]> {
    const suffix = status ? `?status=${status}` : '';
    return this.http
      .get<ApprovalResponse[]>(`${this.baseUrl}/approvals${suffix}`)
      .pipe(catchError(() => of([])));
  }

  approve(id: string): Observable<ApprovalResponse> {
    return this.http.post<ApprovalResponse>(`${this.baseUrl}/approvals/${id}/approve`, {});
  }

  reject(id: string): Observable<ApprovalResponse> {
    return this.http.post<ApprovalResponse>(`${this.baseUrl}/approvals/${id}/reject`, {});
  }

  execute(id: string): Observable<ApprovalResponse> {
    return this.http.post<ApprovalResponse>(`${this.baseUrl}/approvals/${id}/execute`, {});
  }
}
