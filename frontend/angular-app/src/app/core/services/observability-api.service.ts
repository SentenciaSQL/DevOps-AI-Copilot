import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

@Injectable({ providedIn: 'root' })
export class ObservabilityApiService {
  private readonly http = inject(HttpClient);

  dashboard(): Observable<Record<string, unknown>> {
    return this.http.get<Record<string, unknown>>('/api/v1/observability/dashboard');
  }

  audit(): Observable<Array<Record<string, unknown>>> {
    return this.http.get<Array<Record<string, unknown>>>('/api/v1/observability/audit');
  }
}
