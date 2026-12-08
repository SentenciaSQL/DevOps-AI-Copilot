import { Component, Input } from '@angular/core';
import { StatusBadgeComponent } from './status-badge.component';

@Component({
  selector: 'app-metric-card',
  standalone: true,
  imports: [StatusBadgeComponent],
  template: `
    <article class="card metric-card">
      <div class="text-xs text-[var(--text-subtle)] mb-2">{{ title }}</div>
      <div class="text-[1.7rem] font-semibold tracking-tight mb-3">{{ value }}</div>
      <app-status-badge [label]="delta" [tone]="tone" />
    </article>
  `,
})
export class MetricCardComponent {
  @Input({ required: true }) title!: string;
  @Input({ required: true }) value!: string;
  @Input({ required: true }) delta!: string;
  @Input() tone: 'ok' | 'warn' | 'danger' | 'neutral' = 'neutral';
}
