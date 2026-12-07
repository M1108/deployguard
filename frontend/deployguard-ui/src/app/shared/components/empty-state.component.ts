import { Component,input } from '@angular/core';
@Component({selector:'app-empty-state',standalone:true,template:`<section class="empty"><div class="empty-icon">◇</div><h3>{{title()}}</h3><p>{{message()}}</p><ng-content /></section>`}) export class EmptyStateComponent{title=input('Nothing here yet');message=input('New items will appear here.');}
