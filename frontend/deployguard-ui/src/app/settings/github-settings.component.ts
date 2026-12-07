import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { finalize } from 'rxjs';
import { GitHubConnection, Page, Repository } from '../core/models/api.models';
import { GitHubService } from '../core/services/github.service';
import { NotificationService } from '../core/services/notification.service';
import { ConfirmButtonComponent } from '../shared/components/confirm-button.component';
import { EmptyStateComponent } from '../shared/components/empty-state.component';
import { ErrorStateComponent } from '../shared/components/error-state.component';
import { LoadingStateComponent } from '../shared/components/loading-state.component';

@Component({
  standalone: true,
  imports: [DatePipe, FormsModule, RouterLink, ConfirmButtonComponent, EmptyStateComponent, ErrorStateComponent, LoadingStateComponent],
  template: `
    <header class="page-header"><div><span class="eyebrow">INTEGRATIONS</span><h1>GitHub access</h1><p>Connect securely for private repositories, or explore a public profile without OAuth.</p></div></header>
    @if(loading()){<app-loading-state/>}@else if(error()){<app-error-state [message]="error()" (retry)="load()"/>}@else{
      <section class="github-access-grid">
        <article class="panel connection-card"><div class="github-logo">GH</div><div class="grow"><h2>{{connection()?.connected?'GitHub connected':'Connect GitHub'}}</h2>@if(connection()?.connected){<p>Signed in as <a [href]="connection()?.profileUrl" target="_blank" rel="noopener">{{connection()?.username}}</a></p><small>Connected {{connection()?.connectedAt|date:'medium'}}</small>}@else{<p>Authorize DeployGuard for verified ownership and private repository access.</p><small>Requires the production OAuth app. Tokens remain on the backend.</small>}</div>@if(connection()?.connected){<app-confirm-button label="Disconnect" message="Disconnect this GitHub account? Repository access will stop." (confirmed)="disconnect()"/>}@else{<button class="button primary" [disabled]="working()" (click)="connect()">{{working()?'Preparing…':'Connect GitHub'}}</button>}</article>
        <article class="panel public-explorer"><span class="eyebrow">NO OAUTH REQUIRED</span><h2>Explore public repositories</h2><p>Enter a GitHub username. This shows public data only and does not verify account ownership.</p><form #publicForm="ngForm" (ngSubmit)="explore()"><label>GitHub username<input name="publicUsername" [(ngModel)]="publicUsername" required maxlength="39" pattern="[A-Za-z0-9](?:[A-Za-z0-9-]{0,37}[A-Za-z0-9])?" placeholder="octocat" autocomplete="off"></label><button class="button secondary" [disabled]="publicLoading()||publicForm.invalid">{{publicLoading()?'Searching…':'Find public repositories'}}</button></form></article>
      </section>
      @if(publicError()){<div class="alert error" role="alert">{{publicError()}}</div>}
      @if(publicLoading()){<app-loading-state label="Loading public repositories…"/>}@else if(publicResult()){
        <section class="panel public-results"><div class="panel-head"><div><span class="eyebrow">PUBLIC PROFILE</span><h2>{{publicProfile()}} repositories</h2></div></div>
          @if(!publicResult()!.content.length){<app-empty-state title="No public repositories" message="This profile has no public repositories or could not be found."/>}@else{
            <div class="repo-grid">@for(repo of publicResult()!.content;track repo.repositoryId){<a class="repo-card" [routerLink]="['/public',repo.owner,repo.name]"><div class="repo-title"><div><h2>{{repo.fullName}}</h2><span class="badge neutral">public</span></div></div><p>{{repo.description||'No description provided.'}}</p><footer><span>{{repo.language||'Unknown language'}}</span><span>Updated {{repo.updatedAt|date:'mediumDate'}}</span></footer></a>}</div>
            <div class="pagination"><button class="button secondary" [disabled]="publicPage()===0" (click)="publicGo(-1)">Previous</button><span>Page {{publicPage()+1}}</span><button class="button secondary" [disabled]="publicResult()!.content.length<12" (click)="publicGo(1)">Next</button></div>
          }
        </section>
      }
      <section class="info-grid"><article><strong>Encrypted storage</strong><p>Connected access tokens are encrypted by the backend.</p></article><article><strong>Public means public</strong><p>Profile lookup returns public repositories only and never proves ownership.</p></article><article><strong>Private access</strong><p>Use OAuth when private or organization-controlled repositories are required.</p></article></section>
    }`
})
export class GitHubSettingsComponent {
  private github=inject(GitHubService); private notices=inject(NotificationService); private route=inject(ActivatedRoute);
  readonly connection=signal<GitHubConnection|null>(null); readonly loading=signal(true); readonly working=signal(false); readonly error=signal('');
  publicUsername=''; readonly publicProfile=signal(''); readonly publicResult=signal<Page<Repository>|null>(null); readonly publicPage=signal(0); readonly publicLoading=signal(false); readonly publicError=signal('');
  constructor(){const status=this.route.snapshot.queryParamMap.get('status');if(status==='connected')this.notices.show('GitHub connected successfully.','success');if(status==='failed')this.notices.show('GitHub authorization was not completed.','error');this.load();}
  load(){this.loading.set(true);this.error.set('');this.github.connection().pipe(finalize(()=>this.loading.set(false))).subscribe({next:v=>this.connection.set(v),error:()=>this.error.set('Connection status is unavailable. Check backend configuration.')});}
  connect(){this.working.set(true);this.github.authorization().pipe(finalize(()=>this.working.set(false))).subscribe({next:r=>window.location.assign(r.authorizationUrl),error:()=>this.notices.show('GitHub OAuth is not configured. Use public exploration or configure the production OAuth app.','error')});}
  disconnect(){this.working.set(true);this.github.disconnect().pipe(finalize(()=>this.working.set(false))).subscribe({next:()=>{this.notices.show('GitHub disconnected.','success');this.load();},error:()=>this.notices.show('Disconnect failed.','error')});}
  explore(){const username=this.publicUsername.trim();if(!username)return;this.publicProfile.set(username);this.publicPage.set(0);this.loadPublic();}
  publicGo(delta:number){this.publicPage.update(v=>Math.max(0,v+delta));this.loadPublic();}
  private loadPublic(){const username=this.publicProfile();if(!username)return;this.publicLoading.set(true);this.publicError.set('');this.github.publicRepositories(username,this.publicPage(),12).pipe(finalize(()=>this.publicLoading.set(false))).subscribe({next:r=>this.publicResult.set(r),error:e=>{this.publicResult.set(null);this.publicError.set(e?.status===429?'GitHub public API rate limit reached. Try again later.':'Public repositories could not be loaded. Check the username and try again.');}});}
}
