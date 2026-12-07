import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, finalize, shareReplay, tap } from 'rxjs';
import { environment } from '../../../environments/environment';
import { AuthResponse, User } from '../models/api.models';
import { SessionService } from './session.service';
@Injectable({providedIn:'root'}) export class AuthService{
  private http=inject(HttpClient);private session=inject(SessionService);private router=inject(Router);private refreshInFlight?:Observable<AuthResponse>;
  login(value:{email:string;password:string}){return this.http.post<AuthResponse>(`${environment.apiBaseUrl}/auth/login`,value).pipe(tap(r=>this.session.update(r)));}
  register(value:{username:string;email:string;password:string}){return this.http.post<User>(`${environment.apiBaseUrl}/auth/register`,value);}
  me(){return this.http.get<User>(`${environment.apiBaseUrl}/users/me`);}
  refresh(){if(this.refreshInFlight)return this.refreshInFlight;const token=this.session.refreshToken();if(!token)throw new Error('No refresh token');this.refreshInFlight=this.http.post<AuthResponse>(`${environment.apiBaseUrl}/auth/refresh`,{refreshToken:token}).pipe(tap(r=>this.session.update(r)),finalize(()=>this.refreshInFlight=undefined),shareReplay(1));return this.refreshInFlight;}
  logout(){const token=this.session.refreshToken();const finish=()=>{this.session.clear();void this.router.navigate(['/login']);};if(!token){finish();return;}this.http.post<void>(`${environment.apiBaseUrl}/auth/logout`,{refreshToken:token}).subscribe({next:finish,error:finish});}
  expire(){this.session.clear();void this.router.navigate(['/login'],{queryParams:{expired:true}});}
}
