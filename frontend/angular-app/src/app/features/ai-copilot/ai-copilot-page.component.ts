import { Component, signal } from '@angular/core';

@Component({
  selector: 'app-ai-copilot-page',
  standalone: true,
  template: `
    <section class="card p-4">
      <h1 class="text-lg font-semibold mb-2">AI Copilot</h1>
      <p class="text-sm text-slate-400 mb-4">Ask natural language questions about deployments, pipelines, logs, and incidents.</p>

      <div class="space-y-3 mb-4">
        @for (item of messages(); track item.id) {
          <div class="border border-slate-800 rounded-xl p-3">
            <div class="text-xs text-slate-500 mb-1">{{ item.role }}</div>
            <div class="text-sm">{{ item.content }}</div>
          </div>
        }
      </div>

      <div class="flex gap-2">
        <input #q class="flex-1 bg-slate-900/90 border border-slate-700 rounded-md px-3 py-2 text-sm" placeholder="Why did my latest deployment fail?" />
        <button class="bg-blue-600 hover:bg-blue-500 rounded-md px-4 py-2 text-sm" (click)="send(q.value); q.value=''">Send</button>
      </div>
    </section>
  `,
})
export class AiCopilotPageComponent {
  messages = signal([
    {
      id: 1,
      role: 'assistant',
      content: 'I can inspect pipelines, deployments, logs, and incidents. Ask me what you need.',
    },
  ]);

  send(question: string) {
    if (!question.trim()) return;
    this.messages.update((items) => [
      ...items,
      { id: Date.now(), role: 'user', content: question },
      {
        id: Date.now() + 1,
        role: 'assistant',
        content: 'Mock response (Phase 1): backend and AI integration wiring will be connected in later phases.',
      },
    ]);
  }
}
