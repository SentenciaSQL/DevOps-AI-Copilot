import { Component, Input } from '@angular/core';

@Component({
  selector: 'app-status-badge',
  standalone: true,
  template: `
    <span class="status-badge" [attr.data-tone]="tone">{{ label }}</span>
  `,
  styles: [
    `
      .status-badge {
        display: inline-flex;
        align-items: center;
        border-radius: 999px;
        padding: 0.15rem 0.55rem;
        font-size: 0.72rem;
        font-weight: 600;
        letter-spacing: 0.01em;
        text-transform: capitalize;
        border: 1px solid transparent;
      }

      .status-badge[data-tone='ok'],
      .status-badge[data-tone='healthy'],
      .status-badge[data-tone='success'],
      .status-badge[data-tone='connected'],
      .status-badge[data-tone='completed'],
      .status-badge[data-tone='resolved'],
      .status-badge[data-tone='mitigated'] {
        color: #7decc0;
        background: rgba(56, 201, 146, 0.14);
        border-color: rgba(56, 201, 146, 0.28);
      }

      .status-badge[data-tone='warn'],
      .status-badge[data-tone='warning'],
      .status-badge[data-tone='degraded'],
      .status-badge[data-tone='queued'],
      .status-badge[data-tone='running'],
      .status-badge[data-tone='investigating'],
      .status-badge[data-tone='awaiting_approval'],
      .status-badge[data-tone='medium'] {
        color: #f6c778;
        background: rgba(245, 166, 35, 0.14);
        border-color: rgba(245, 166, 35, 0.28);
      }

      .status-badge[data-tone='danger'],
      .status-badge[data-tone='critical'],
      .status-badge[data-tone='failed'],
      .status-badge[data-tone='error'],
      .status-badge[data-tone='disconnected'],
      .status-badge[data-tone='high'],
      .status-badge[data-tone='open'] {
        color: #ff9eab;
        background: rgba(232, 78, 108, 0.14);
        border-color: rgba(232, 78, 108, 0.28);
      }

      .status-badge[data-tone='neutral'],
      .status-badge[data-tone='unknown'],
      .status-badge[data-tone='cancelled'],
      .status-badge[data-tone='low'] {
        color: #a9b7d4;
        background: rgba(148, 163, 184, 0.12);
        border-color: rgba(148, 163, 184, 0.24);
      }
    `,
  ],
})
export class StatusBadgeComponent {
  @Input({ required: true }) label!: string;
  @Input() tone = 'neutral';
}
