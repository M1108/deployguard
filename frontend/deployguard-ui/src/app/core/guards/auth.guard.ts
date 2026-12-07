import { inject } from '@angular/core';import { CanActivateFn, Router } from '@angular/router';import { SessionService } from '../services/session.service';
export const authGuard:CanActivateFn=(_r,s)=>inject(SessionService).authenticated()||inject(Router).createUrlTree(['/login'],{queryParams:{returnUrl:s.url}});
export const guestGuard:CanActivateFn=()=>!inject(SessionService).authenticated()||inject(Router).createUrlTree(['/dashboard']);
