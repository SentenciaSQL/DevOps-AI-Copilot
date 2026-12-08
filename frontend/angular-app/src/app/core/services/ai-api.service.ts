import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { AuthService } from './auth.service';

export interface AiExecutionResponse {
  id: string;
  status: string;
  provider: string;
  environment: string;
  prompt: string;
  responseSummary?: string | null;
  findings: string[];
  recommendations: string[];
  toolCalls: Array<Record<string, unknown>>;
  requiresApproval: boolean;
  errorMessage?: string | null;
  startedAt: string;
  finishedAt?: string | null;
}

export interface StartAiExecutionRequest {
  prompt: string;
  provider?: string;
  environment?: string;
  projectId?: string;
  mcpServerId?: string;
  availableTools?: string[];
  toolArguments?: Record<string, unknown>;
}

@Injectable({ providedIn: 'root' })
export class AiApiService {
  private readonly http = inject(HttpClient);
  private readonly auth = inject(AuthService);
  private readonly baseUrl = '/api/v1/ai/executions';

  start(request: StartAiExecutionRequest): Observable<AiExecutionResponse> {
    return this.http.post<AiExecutionResponse>(this.baseUrl, request);
  }

  get(id: string): Observable<AiExecutionResponse> {
    return this.http.get<AiExecutionResponse>(`${this.baseUrl}/${id}`);
  }

  list(): Observable<AiExecutionResponse[]> {
    return this.http.get<AiExecutionResponse[]>(this.baseUrl);
  }

  /**
   * Subscribe to Java SSE progress events for an execution.
   * Returns an unsubscribe function.
   */
  stream(executionId: string, onEvent: (event: Record<string, unknown>) => void): () => void {
    const token = this.auth.token();
    const qs = token ? `?access_token=${encodeURIComponent(token)}` : '';
    const source = new EventSource(`${this.baseUrl}/${executionId}/stream${qs}`);

    const handler = (evt: MessageEvent) => {
      try {
        const parsed = JSON.parse(String(evt.data)) as Record<string, unknown>;
        onEvent(parsed);
      } catch {
        onEvent({ type: evt.type || 'message', raw: evt.data });
      }
    };

    [
      'started',
      'analyzing',
      'analysis_completed',
      'tool_started',
      'tool_finished',
      'completed',
      'failed',
      'persisted',
      'snapshot',
      'done',
      'timeout',
      'message',
    ].forEach((name) => source.addEventListener(name, handler as EventListener));

    source.onerror = () => {
      onEvent({ type: 'stream_error', message: 'SSE connection error' });
      source.close();
    };

    return () => source.close();
  }
}
