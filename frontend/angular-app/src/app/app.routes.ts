import { Routes } from '@angular/router';
import { OverviewPageComponent } from './features/overview/overview-page.component';
import { AiCopilotPageComponent } from './features/ai-copilot/ai-copilot-page.component';
import { InfrastructurePageComponent } from './features/infrastructure/infrastructure-page.component';
import { PipelinesPageComponent } from './features/pipelines/pipelines-page.component';
import { IncidentsPageComponent } from './features/incidents/incidents-page.component';
import { IntegrationsPageComponent } from './features/integrations/integrations-page.component';
import { ExecutionHistoryPageComponent } from './features/history/execution-history-page.component';
import { SettingsPageComponent } from './features/settings/settings-page.component';

export const appRoutes: Routes = [
  { path: '', redirectTo: 'overview', pathMatch: 'full' },
  { path: 'overview', component: OverviewPageComponent },
  { path: 'ai-copilot', component: AiCopilotPageComponent },
  { path: 'infrastructure', component: InfrastructurePageComponent },
  { path: 'pipelines', component: PipelinesPageComponent },
  { path: 'incidents', component: IncidentsPageComponent },
  { path: 'integrations', component: IntegrationsPageComponent },
  { path: 'history', component: ExecutionHistoryPageComponent },
  { path: 'settings', component: SettingsPageComponent },
];
