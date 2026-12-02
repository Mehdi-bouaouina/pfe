import { Routes } from '@angular/router';
import { authGuard } from '../../core/guards/auth.guard';

import { DashboardLayoutComponent } from './pages/dashboard-layout/dashboard-layout';
import { DashboardComponent } from './pages/dashboard/dashboard';
import { MetalsComponent } from './pages/metals/metals';
import { PartsComponent } from './pages/parts/parts';
import { ProfileComponent } from './pages/profile/profile';
import { CreateUserComponent } from './pages/create-user/create-user';
import { ImportExcelComponent } from './pages/import-excel/import-excel';
import { MetalDetailsComponent } from './pages/metal-details/metal-details';
import { MultisourcingComponent } from './pages/multisourcing/multisourcing';
import { ImportSustainabilityComponent } from './pages/import-sustainability/import-sustainability';

export const DASHBOARD_ROUTES: Routes = [
  {
    path: '',
    component: DashboardLayoutComponent,
    canActivate: [authGuard],
    children: [
      { path: '', component: DashboardComponent },

      {
        path: 'metals',
        component: MetalsComponent,
        canActivate: [authGuard],
        data: { roles: ['ADMIN', 'METALS_USER'] },
      },

      {
        path: 'metals/:metalName',
        component: MetalDetailsComponent,
        canActivate: [authGuard],
        data: { roles: ['ADMIN', 'METALS_USER'] },
      },

      {
        path: 'comparison',
        canActivate: [authGuard],
        data: { roles: ['ADMIN', 'METALS_USER'] },
        loadChildren: () =>
          import('../comparison/comparison.routes').then((m) => m.COMPARISON_ROUTES),
      },

      {
        path: 'multisourcing',
        component: MultisourcingComponent,
        canActivate: [authGuard],
        data: { roles: ['ADMIN', 'MULTISOURCING_USER'] },
      },

      {
        path: 'sustainability',
        canActivate: [authGuard],
        data: { roles: ['ADMIN', 'SUSTAINABILITY_USER'] },
        loadComponent: () =>
          import('./pages/sustainability/sustainability').then((m) => m.SustainabilityComponent),
      },

      {
        path: 'sustainability/supplier/:supplierName',
        canActivate: [authGuard],
        data: { roles: ['ADMIN', 'SUSTAINABILITY_USER'] },
        loadComponent: () =>
          import('./pages/supplier-sustainability-details/supplier-sustainability-details').then(
            (m) => m.SupplierSustainabilityDetailsComponent,
          ),
      },
      {
        path: 'sustainability/score-details',
        canActivate: [authGuard],
        data: { roles: ['ADMIN', 'SUSTAINABILITY_USER'] },
        loadComponent: () =>
          import('./pages/supplier-score/supplier-score').then(
            (m) => m.SupplierScoreDetailsComponent,
          ),
      },

      {
        path: 'import-sustainability',
        component: ImportSustainabilityComponent,
        canActivate: [authGuard],
        data: { roles: ['ADMIN'] },
      },

      {
        path: 'parts',
        component: PartsComponent,
        canActivate: [authGuard],
        data: { roles: ['ADMIN', 'METALS_USER'] },
      },

      {
        path: 'profile',
        component: ProfileComponent,
      },

      {
        path: 'create-user',
        component: CreateUserComponent,
        canActivate: [authGuard],
        data: { roles: ['ADMIN'] },
      },

      {
        path: 'import-excel/:type',
        component: ImportExcelComponent,
        canActivate: [authGuard],
        data: { roles: ['ADMIN'] },
      },
    ],
  },
];
