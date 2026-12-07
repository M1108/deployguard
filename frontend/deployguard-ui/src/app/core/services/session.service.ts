import { Injectable, computed, signal } from '@angular/core';
import { AuthResponse, User } from '../models/api.models';
interface SessionData { accessToken:string; accessTokenExpiresAt:string; refreshToken:string; refreshTokenExpiresAt:string; user:User; }
@Injectable({providedIn:'root'}) export class SessionService {
  private readonly key='deployguard.session'; private readonly state=signal<SessionData|null>(this.read());
  readonly user=computed(()=>this.state()?.user??null); readonly authenticated=computed(()=>!!this.state()?.accessToken);
  accessToken(){return this.state()?.accessToken??null;} refreshToken(){return this.state()?.refreshToken??null;}
  update(r:AuthResponse){const value:SessionData={accessToken:r.accessToken,accessTokenExpiresAt:r.accessTokenExpiresAt,refreshToken:r.refreshToken,refreshTokenExpiresAt:r.refreshTokenExpiresAt,user:r.user};sessionStorage.setItem(this.key,JSON.stringify(value));this.state.set(value);}
  clear(){sessionStorage.removeItem(this.key);this.state.set(null);}
  private read():SessionData|null{try{const raw=sessionStorage.getItem(this.key);return raw?JSON.parse(raw) as SessionData:null;}catch{sessionStorage.removeItem(this.key);return null;}}
}
