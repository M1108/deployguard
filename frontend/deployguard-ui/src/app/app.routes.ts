import { Routes } from '@angular/router';
import { authGuard, guestGuard } from './core/guards/auth.guard';

export const routes: Routes = [
  { path:'', redirectTo:'dashboard', pathMatch:'full' },
  { path:'', canActivate:[guestGuard], loadComponent:()=>import('./auth/auth-layout.component').then(m=>m.AuthLayoutComponent), children:[
    { path:'login', loadComponent:()=>import('./auth/login.component').then(m=>m.LoginComponent) },
    { path:'register', loadComponent:()=>import('./auth/register.component').then(m=>m.RegisterComponent) }
  ]},
  { path:'', canActivate:[authGuard], loadComponent:()=>import('./layout/shell.component').then(m=>m.ShellComponent), children:[
    { path:'dashboard', loadComponent:()=>import('./dashboard/dashboard.component').then(m=>m.DashboardComponent) },
    { path:'repositories', loadComponent:()=>import('./repositories/repository-list.component').then(m=>m.RepositoryListComponent) },
    { path:'repositories/:id', loadComponent:()=>import('./repositories/repository-detail.component').then(m=>m.RepositoryDetailComponent) },
    { path:'repositories/:id/commits/:sha', loadComponent:()=>import('./commits/commit-detail.component').then(m=>m.CommitDetailComponent) },
    { path:'analyses', loadComponent:()=>import('./analysis/analysis-history.component').then(m=>m.AnalysisHistoryComponent) },
    { path:'analyses/:id', loadComponent:()=>import('./analysis/analysis-detail.component').then(m=>m.AnalysisDetailComponent) },
    { path:'settings/github', loadComponent:()=>import('./settings/github-settings.component').then(m=>m.GitHubSettingsComponent) },
    { path:'public/:owner/:name', loadComponent:()=>import('./repositories/public-repository.component').then(m=>m.PublicRepositoryComponent) },
    { path:'public/:owner/:name/commits/:sha', loadComponent:()=>import('./commits/public-commit.component').then(m=>m.PublicCommitComponent) }
  ]},
  { path:'**', redirectTo:'dashboard' }
];
