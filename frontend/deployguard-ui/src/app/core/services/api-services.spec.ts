import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { AuthService } from './auth.service';
import { SessionService } from './session.service';
import { GitHubService } from './github.service';
import { AnalysisService } from './analysis.service';
import { environment } from '../../../environments/environment';

describe('frontend API services',()=>{
  let http:HttpTestingController;
  beforeEach(()=>{sessionStorage.clear();TestBed.configureTestingModule({providers:[provideHttpClient(),provideHttpClientTesting(),provideRouter([])]});http=TestBed.inject(HttpTestingController);});
  afterEach(()=>http.verify());

  it('stores authenticated session only in sessionStorage',()=>{
    const auth=TestBed.inject(AuthService),session=TestBed.inject(SessionService);
    auth.login({email:'dev@example.com',password:'StrongPass!123'}).subscribe();
    http.expectOne(`${environment.apiBaseUrl}/auth/login`).flush({accessToken:'access',tokenType:'Bearer',accessTokenExpiresAt:'2026-01-01T00:15:00Z',refreshToken:'refresh',refreshTokenExpiresAt:'2026-02-01T00:00:00Z',user:{id:1,username:'dev',email:'dev@example.com',roles:['USER'],createdAt:'2026-01-01T00:00:00Z'}});
    expect(session.accessToken()).toBe('access');expect(localStorage.getItem('deployguard.session')).toBeNull();expect(sessionStorage.getItem('deployguard.session')).toContain('refresh');
  });

  it('maps repository filters to the existing backend contract',()=>{
    TestBed.inject(GitHubService).repositories({search:'guard',visibility:'private',page:2,size:12}).subscribe(r=>expect(r.content).toEqual([]));
    const request=http.expectOne(r=>r.url===`${environment.apiBaseUrl}/github/repositories`);expect(request.request.params.get('search')).toBe('guard');expect(request.request.params.get('visibility')).toBe('private');expect(request.request.params.get('page')).toBe('2');request.flush({content:[],page:2,size:12,totalElements:0,totalPages:0});
  });

  it('uses the explicit re-run endpoint and preserves typed response data',()=>{
    TestBed.inject(AnalysisService).rerun(42).subscribe(r=>expect(r.rulesetVersion).toBe('1.0.0'));
    const request=http.expectOne(`${environment.apiBaseUrl}/analyses/42/re-run`);expect(request.request.method).toBe('POST');request.flush({id:43,repositoryId:10,commitSha:'abcdef1',riskScore:20,riskLevel:'MEDIUM',rulesetVersion:'1.0.0',evidenceCompleteness:'COMPLETE',evidenceLimitations:[],analyzedAt:'2026-01-01T00:00:00Z',findings:[],reusedExisting:false});
  });
});
