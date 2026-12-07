import { Component,input } from '@angular/core';
@Component({selector:'app-loading-state',standalone:true,template:`<div class="state" role="status"><span class="spinner"></span><span>{{label()}}</span></div>`}) export class LoadingStateComponent{label=input('Loading…');}
