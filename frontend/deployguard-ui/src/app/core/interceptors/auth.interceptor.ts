import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, switchMap, throwError } from 'rxjs';
import { environment } from '../../../environments/environment';
import { AuthService } from '../services/auth.service';import { SessionService } from '../services/session.service';
export const authInterceptor:HttpInterceptorFn=(request,next)=>{const session=inject(SessionService),auth=inject(AuthService),token=session.accessToken();const api=request.url.startsWith(environment.apiBaseUrl),authCall=/\/auth\/(login|register|refresh|logout)$/.test(request.url);const outgoing=api&&token&&!authCall?request.clone({setHeaders:{Authorization:`Bearer ${token}`}}):request;return next(outgoing).pipe(catchError(error=>{if(!(error instanceof HttpErrorResponse)||error.status!==401||!api||authCall||!session.refreshToken())return throwError(()=>error);return auth.refresh().pipe(switchMap(r=>next(request.clone({setHeaders:{Authorization:`Bearer ${r.accessToken}`}}))),catchError(e=>{auth.expire();return throwError(()=>e);}));}));};
