import { Injectable, signal } from '@angular/core';
export interface Notice{id:number;type:'success'|'error'|'info';message:string;}
@Injectable({providedIn:'root'}) export class NotificationService{private next=1;readonly notices=signal<Notice[]>([]);show(message:string,type:Notice['type']='info'){const id=this.next++;this.notices.update(v=>[...v,{id,type,message}]);setTimeout(()=>this.dismiss(id),5000);}dismiss(id:number){this.notices.update(v=>v.filter(n=>n.id!==id));}}
