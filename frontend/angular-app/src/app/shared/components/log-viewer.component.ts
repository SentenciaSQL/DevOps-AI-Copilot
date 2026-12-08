import { Component, Input, computed, signal } from '@angular/core';

/**
 * Monaco-style log viewer for Phase 2.
 * Uses a lightweight editor surface now; full monaco-editor bundling can be
 * wired later once the Angular esbuild asset pipeline for worker/fonts is ready.
 */
@Component({
  selector: 'app-log-viewer',
  standalone: true,
  template: `
    <div class="log-shell">
      <div class="log-toolbar">
        <span>{{ title }}</span>
        <span class="muted">{{ sourceNote }}</span>
      </div>
      <div class="log-body">
        <div class="gutter" aria-hidden="true">
          @for (line of lines(); track $index) {
            <div>{{ $index + 1 }}</div>
          }
        </div>
        <pre class="log-content">{{ content }}</pre>
      </div>
    </div>
  `,
  styles: [
    `
      .log-shell {
        border: 1px solid var(--border);
        border-radius: 12px;
        overflow: hidden;
        background: #0a101b;
      }
      .log-toolbar {
        display: flex;
        justify-content: space-between;
        gap: 1rem;
        padding: 0.65rem 0.9rem;
        border-bottom: 1px solid var(--border);
        font-size: 0.78rem;
        color: var(--text-subtle);
      }
      .muted {
        opacity: 0.8;
      }
      .log-body {
        display: grid;
        grid-template-columns: auto 1fr;
        max-height: 280px;
        overflow: auto;
      }
      .gutter {
        padding: 0.9rem 0.55rem 0.9rem 0.75rem;
        border-right: 1px solid #1b273b;
        color: #667691;
        font-family: "IBM Plex Mono", ui-monospace, SFMono-Regular, Menlo, monospace;
        font-size: 0.74rem;
        line-height: 1.55;
        text-align: right;
        user-select: none;
      }
      .log-content {
        margin: 0;
        padding: 0.9rem 1rem;
        font-family: "IBM Plex Mono", ui-monospace, SFMono-Regular, Menlo, monospace;
        font-size: 0.78rem;
        line-height: 1.55;
        color: #d7e0f2;
        white-space: pre-wrap;
        word-break: break-word;
      }
    `,
  ],
})
export class LogViewerComponent {
  private readonly contentSignal = signal('');

  @Input({ required: true })
  set content(value: string) {
    this.contentSignal.set(value ?? '');
  }
  get content(): string {
    return this.contentSignal();
  }

  @Input() title = 'Execution logs';
  @Input() sourceNote = 'Simulated data · Phase 2';
  @Input() language = 'plaintext';

  readonly lines = computed(() => {
    const text = this.contentSignal();
    return text.length ? text.split('\n') : [''];
  });
}
