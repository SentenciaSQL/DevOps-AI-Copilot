import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, catchError, map, of } from 'rxjs';
import {
  IntegrationStatus,
  McpIntegration,
  McpTool,
} from '../models/platform.models';

export interface McpServerApiModel {
  id: string;
  name: string;
  kind: string;
  transport: string;
  endpointOrCommand: string;
  enabled: boolean;
  allowlisted: boolean;
  status: string;
  lastError?: string | null;
  lastCheckedAt?: string | null;
  tools: Array<{
    id?: string | null;
    name: string;
    description: string;
    readOnly: boolean;
    source: string;
  }>;
  dataMode: string;
}

export interface McpExecutionApiModel {
  id: string;
  serverId: string;
  toolName: string;
  readOnly: boolean;
  status: string;
  durationMs: number;
  requestJson?: string | null;
  responseJson?: string | null;
  errorMessage?: string | null;
  startedAt: string;
  finishedAt?: string | null;
}

export interface ConnectionTestResult {
  serverId: string;
  success: boolean;
  message: string;
  protocolVersion?: string | null;
  status: string;
}

export type ServerListResult =
  | { ok: true; servers: McpServerApiModel[] }
  | { ok: false; servers: McpServerApiModel[]; error: string };

@Injectable({ providedIn: 'root' })
export class McpApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/v1';

  listServers(): Observable<ServerListResult> {
    return this.http.get<McpServerApiModel[]>(`${this.baseUrl}/mcp/servers`).pipe(
      map((servers) => ({ ok: true as const, servers })),
      catchError((err) =>
        of({
          ok: false as const,
          servers: [] as McpServerApiModel[],
          error: err?.message || 'backend unavailable',
        }),
      ),
    );
  }

  createServer(payload: {
    name: string;
    kind: string;
    transportType: string;
    endpointOrCommand: string;
  }): Observable<McpServerApiModel> {
    return this.http.post<McpServerApiModel>(`${this.baseUrl}/mcp/servers`, {
      ...payload,
      enabled: true,
      allowlisted: true,
    });
  }

  updateServer(
    id: string,
    payload: Partial<{
      name: string;
      transportType: string;
      endpointOrCommand: string;
      enabled: boolean;
      allowlisted: boolean;
    }>,
  ): Observable<McpServerApiModel> {
    return this.http.put<McpServerApiModel>(`${this.baseUrl}/mcp/servers/${id}`, payload);
  }

  testConnection(id: string): Observable<ConnectionTestResult> {
    return this.http.post<ConnectionTestResult>(`${this.baseUrl}/mcp/servers/${id}/test`, {});
  }

  discoverTools(id: string): Observable<{
    serverId: string;
    success: boolean;
    message: string;
    tools: McpServerApiModel['tools'];
  }> {
    return this.http.post<{
      serverId: string;
      success: boolean;
      message: string;
      tools: McpServerApiModel['tools'];
    }>(`${this.baseUrl}/mcp/servers/${id}/discover`, {});
  }

  executeTool(
    serverId: string,
    toolName: string,
    argumentsPayload: Record<string, unknown> = {},
    approveMutating = false,
  ) {
    return this.http.post(`${this.baseUrl}/mcp/servers/${serverId}/tools/${toolName}/execute`, {
      arguments: argumentsPayload,
      approveMutating,
    });
  }

  listExecutions(serverId?: string): Observable<McpExecutionApiModel[]> {
    const suffix = serverId ? `?serverId=${serverId}` : '';
    return this.http
      .get<McpExecutionApiModel[]>(`${this.baseUrl}/mcp/executions${suffix}`)
      .pipe(catchError(() => of([])));
  }

  toIntegration(model: McpServerApiModel): McpIntegration & { dataMode: string } {
    const status = this.mapStatus(model.status);
    const tools: McpTool[] = (model.tools || []).map((tool) => ({
      name: tool.name,
      description: `${tool.description}${tool.source === 'REFERENCE_CATALOG' ? ' (reference catalog)' : ''}`,
      readOnly: tool.readOnly,
    }));

    return {
      id: model.id,
      name: model.name,
      kind: this.mapKind(model.kind),
      transport: model.transport === 'STDIO' ? 'STDIO' : 'STREAMABLE_HTTP',
      endpoint: model.endpointOrCommand,
      status,
      enabled: model.enabled,
      lastCheckedAt: model.lastCheckedAt || 'never',
      lastError: model.lastError || undefined,
      tools,
      dataMode: model.dataMode,
    };
  }

  private mapKind(kind: string): McpIntegration['kind'] {
    switch (kind.toUpperCase()) {
      case 'GITHUB':
        return 'GitHub';
      case 'JENKINS':
        return 'Jenkins';
      case 'KUBERNETES':
        return 'Kubernetes';
      default:
        return 'Custom';
    }
  }

  private mapStatus(status: string): IntegrationStatus {
    switch (status.toLowerCase()) {
      case 'connected':
        return 'connected';
      case 'warning':
        return 'warning';
      case 'error':
        return 'error';
      default:
        return 'disconnected';
    }
  }
}
