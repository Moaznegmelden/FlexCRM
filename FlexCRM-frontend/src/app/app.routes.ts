import { Routes } from '@angular/router';
import { MainLayoutComponent } from './layout/main-layout/main-layout';
import { OverviewPageComponent } from './features/overview/overview';
import { LoginPageComponent } from './features/auth/login';
import { LeadsPageComponent } from './features/leads/leads';
import { PlatformHomePageComponent } from './features/platform/platform-home';
import { PlatformAccountsPageComponent } from './features/platform/platform-accounts';
import { PlatformCompanyImplementationPageComponent } from './features/platform/platform-company-implementation';
import { TeamAccessPageComponent } from './features/team/team-access';
import { CrmCompaniesPageComponent } from './features/companies/companies';
import { CrmContactsPageComponent } from './features/contacts/contacts';
import { CampaignsPageComponent } from './features/campaigns/campaigns';
import { CrmDealsPageComponent } from './features/deals/deals';
import { CrmTasksPageComponent } from './features/tasks/tasks';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'login' },
  { path: 'login', component: LoginPageComponent },
  { path: 'platform', component: PlatformHomePageComponent },
  { path: 'platform/accounts', component: PlatformAccountsPageComponent },
  { path: 'platform/companies/new', component: PlatformCompanyImplementationPageComponent },
  {
    path: '',
    component: MainLayoutComponent,
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'overview' },
      { path: 'overview', component: OverviewPageComponent },
      { path: 'campaigns', component: CampaignsPageComponent },
      { path: 'leads', component: LeadsPageComponent },
      { path: 'companies', component: CrmCompaniesPageComponent },
      { path: 'contacts', component: CrmContactsPageComponent },
      { path: 'deals', component: CrmDealsPageComponent },
      { path: 'tasks', component: CrmTasksPageComponent },
      { path: 'team', component: TeamAccessPageComponent },
      { path: '**', redirectTo: 'overview' }
    ]
  }
];
