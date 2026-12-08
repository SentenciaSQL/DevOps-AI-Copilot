import { Routes } from '@angular/router';
import { authGuard } from './core/guards/auth.guard';
import { OverviewPageComponent } from './features/overview/overview-page.component';
import { AiCopilotPageComponent } from './features/ai-copilot/ai-copilot-page.component';
import { InfrastructurePageComponent } from './features/infrastructure/infrastructure-page.component';
import { PipelinesPageComponent } from './features/pipelines/pipelines-page.component';
import { IncidentsPageComponent } from './features/incidents/incidents-page.component';
import { IntegrationsPageComponent } from './features/integrations/integrations-page.component';
import { ExecutionHistoryPageComponent } from './features/history/execution-history-page.component';
import { SettingsPageComponent } from './features/settings/settings-page.component';
import { LoginPageComponent } from './features/login/login-page.component';
import { ObservabilityPageComponent } from './features/observability/observability-page.component';
import { AutomationsPageComponent } from './features/automations/automations-page.component';
import { OrganizationPageComponent } from './features/organization/organization-page.component';
import { OnboardingPageComponent } from './features/onboarding/onboarding-page.component';
import { MarketplacePageComponent } from './features/marketplace/marketplace-page.component';
import { AnalyticsPageComponent } from './features/analytics/analytics-page.component';

export const appRoutes: Routes = [
  { path: 'login', component: LoginPageComponent },
  { path: '', redirectTo: 'overview', pathMatch: 'full' },
  { path: 'overview', component: OverviewPageComponent, canActivate: [authGuard] },
  { path: 'onboarding', component: OnboardingPageComponent, canActivate: [authGuard] },
  { path: 'ai-copilot', component: AiCopilotPageComponent, canActivate: [authGuard] },
  { path: 'infrastructure', component: InfrastructurePageComponent, canActivate: [authGuard] },
  { path: 'pipelines', component: PipelinesPageComponent, canActivate: [authGuard] },
  { path: 'incidents', component: IncidentsPageComponent, canActivate: [authGuard] },
  { path: 'integrations', component: IntegrationsPageComponent, canActivate: [authGuard] },
  { path: 'marketplace', component: MarketplacePageComponent, canActivate: [authGuard] },
  { path: 'automations', component: AutomationsPageComponent, canActivate: [authGuard] },
  { path: 'history', component: ExecutionHistoryPageComponent, canActivate: [authGuard] },
  { path: 'observability', component: ObservabilityPageComponent, canActivate: [authGuard] },
  { path: 'analytics', component: AnalyticsPageComponent, canActivate: [authGuard] },
  { path: 'organization', component: OrganizationPageComponent, canActivate: [authGuard] },
  { path: 'settings', component: SettingsPageComponent, canActivate: [authGuard] },
];
