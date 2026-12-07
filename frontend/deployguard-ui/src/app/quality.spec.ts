import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, provideRouter, Router } from '@angular/router';
import { of } from 'rxjs';
import { LoginComponent } from './auth/login.component';
import { RegisterComponent } from './auth/register.component';
import { authGuard } from './core/guards/auth.guard';
import { authInterceptor } from './core/interceptors/auth.interceptor';
import { AuthResponse, CommitDetail } from './core/models/api.models';
import { AnalysisService } from './core/services/analysis.service';
import { GitHubService } from './core/services/github.service';
import { NotificationService } from './core/services/notification.service';
import { SessionService } from './core/services/session.service';
import { CommitDetailComponent } from './commits/commit-detail.component';
import { DashboardComponent } from './dashboard/dashboard.component';
import { environment } from '../environments/environment';

const authResponse: AuthResponse={accessToken:'access',tokenType:'Bearer',accessTokenExpiresAt:'2026-01-01T00:15:00Z',refreshToken:'refresh',refreshTokenExpiresAt:'2026-02-01T00:00:00Z',user:{id:1,username:'dev',email:'dev@example.com',roles:['USER'],createdAt:'2026-01-01T00:00:00Z'}};

describe('authentication UI quality',()=>{
  beforeEach(()=>TestBed.configureTestingModule({imports:[LoginComponent,RegisterComponent],providers:[provideHttpClient(),provideHttpClientTesting(),provideRouter([])]}));
  it('rejects invalid login input',()=>{const fixture=TestBed.createComponent(LoginComponent);expect(fixture.componentInstance.form.invalid).toBe(true);fixture.componentInstance.form.setValue({email:'invalid',password:''});expect(fixture.componentInstance.form.invalid).toBe(true);});
  it('enforces registration password and username rules',()=>{const fixture=TestBed.createComponent(RegisterComponent);fixture.componentInstance.form.setValue({username:'x',email:'bad',password:'weak'});expect(fixture.componentInstance.form.invalid).toBe(true);fixture.componentInstance.form.setValue({username:'valid-user',email:'dev@example.com',password:'StrongPass!123'});expect(fixture.componentInstance.form.valid).toBe(true);});
});

describe('guard and refresh interceptor',()=>{
  let http:HttpTestingController;
  beforeEach(()=>{sessionStorage.clear();TestBed.configureTestingModule({providers:[provideRouter([]),provideHttpClient(withInterceptors([authInterceptor])),provideHttpClientTesting()]});http=TestBed.inject(HttpTestingController);});
  afterEach(()=>http.verify());
  it('redirects unauthenticated protected navigation',()=>{const result=TestBed.runInInjectionContext(()=>authGuard({} as never,{url:'/dashboard'} as never));expect(String(result)).toContain('/login');});
  it('refreshes once and retries a protected request with the rotated access token',()=>{TestBed.inject(SessionService).update(authResponse);let completed=false;TestBed.inject(HttpClient).get(`${environment.apiBaseUrl}/users/me`).subscribe(()=>completed=true);const first=http.expectOne(`${environment.apiBaseUrl}/users/me`);expect(first.request.headers.get('Authorization')).toBe('Bearer access');first.flush({}, {status:401,statusText:'Unauthorized'});const refresh=http.expectOne(`${environment.apiBaseUrl}/auth/refresh`);expect(refresh.request.body).toEqual({refreshToken:'refresh'});refresh.flush({...authResponse,accessToken:'rotated',refreshToken:'rotated-refresh'});const retry=http.expectOne(`${environment.apiBaseUrl}/users/me`);expect(retry.request.headers.get('Authorization')).toBe('Bearer rotated');retry.flush(authResponse.user);expect(completed).toBe(true);});
});

describe('commit and dashboard rendering',()=>{
  const commit:CommitDetail={repositoryId:1,sha:'abcdef1',message:'Safe render',author:'Dev',timestamp:'2026-01-01T00:00:00Z',parents:[],additions:1,deletions:0,totalChanges:1,evidenceCompleteness:'COMPLETE',evidenceLimitations:[],files:[{path:'unsafe.html',previousPath:null,status:'modified',additions:1,deletions:0,changes:1,patch:' + <script>window.bad=true</script>'.trimStart(),patchAvailable:true,evidenceNote:null}]};
  it('renders patch text without creating executable script elements',async()=>{TestBed.configureTestingModule({imports:[CommitDetailComponent],providers:[{provide:ActivatedRoute,useValue:{snapshot:{paramMap:{get:(key:string)=>key==='id'?'1':'abcdef1'}}}},{provide:GitHubService,useValue:{commit:()=>of(commit)}},{provide:AnalysisService,useValue:{analyze:()=>of({})}},{provide:Router,useValue:{navigate:()=>Promise.resolve(true)}},{provide:NotificationService,useValue:{show:()=>{}}}]});const fixture=TestBed.createComponent(CommitDetailComponent);fixture.detectChanges();await fixture.whenStable();expect(fixture.nativeElement.querySelector('.diff')?.textContent).toContain('<script>');expect(fixture.nativeElement.querySelector('.diff script')).toBeNull();});
  it('shows real dashboard metrics returned by backend services',async()=>{TestBed.configureTestingModule({imports:[DashboardComponent],providers:[provideRouter([]),{provide:GitHubService,useValue:{connection:()=>of({connected:true,username:'octocat',profileUrl:null,status:'ACTIVE',connectedAt:'2026-01-01'}),repositories:()=>of({content:[],page:0,size:1,totalElements:7,totalPages:7})}},{provide:AnalysisService,useValue:{summary:()=>of({totalAnalyses:3,averageRiskScore:42,byRiskLevel:{LOW:1,MEDIUM:0,HIGH:1,CRITICAL:1}}),history:()=>of({content:[],page:0,size:5,totalElements:0,totalPages:0})}}]});const fixture=TestBed.createComponent(DashboardComponent);fixture.detectChanges();await fixture.whenStable();expect(fixture.nativeElement.textContent).toContain('octocat');expect(fixture.nativeElement.textContent).toContain('7');expect(fixture.nativeElement.textContent).toContain('3');});
});
