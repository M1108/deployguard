import { Component, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { finalize } from 'rxjs';
import { environment } from '../../environments/environment';
import { Finding, RiskLevel, EvidenceCompleteness } from '../core/models/api.models';

interface Analysis {
  score: number;
  riskLevel: RiskLevel;
  findings: Finding[];
  evidenceCompleteness: EvidenceCompleteness;
  evidenceLimitations: string[];
  rulesetVersion: string;
}
interface Review {
  base: string;
  head: string;
  analysis: Analysis;
  history: {
    sampled: number;
    inspected: number;
    hotspots: { path: string; touches: number }[];
    related: { path: string; companion: string; together: number; touches: number }[];
  } | null;
}
interface Recorded {base: string; head: string; outcome: string; analysis: Analysis}

@Component({
  selector: 'app-release-review',
  standalone: true,
  imports: [FormsModule],
  styles: [`
    :host {display:block;margin:1rem 0;overflow-wrap:anywhere}
    form,.controls {display:flex;align-items:end;flex-wrap:wrap;gap:1rem;margin:1rem 0}
    label {display:grid;gap:.35rem}
    input,select {padding:.55rem;border:1px solid var(--line);border-radius:6px;max-width:100%}
    summary {cursor:pointer;font-weight:600}
  `],
  template: `
    <details class="panel"><summary>Compare releases</summary>
      <form (ngSubmit)="compare()">
        <label>From tag or commit SHA<input name="from" required maxlength="128" [(ngModel)]="from"></label>
        <label>To tag or commit SHA<input name="to" required maxlength="128" [(ngModel)]="to"></label>
        <label><span><input type="checkbox" name="history" [(ngModel)]="history"> Include file history (up to 10 commits)</span></label>
        <button class="button primary" [disabled]="busy() || !from.trim() || !to.trim()">Analyze changes</button>
      </form>
      @if(busy()){<p role="status">Loading release data…</p>}
      @if(message()){<p role="status">{{message()}}</p>}
      @if(result(); as r){
        <h2>{{r.analysis.riskLevel}} · {{r.analysis.score}} / 100</h2>
        <p><code>{{r.base.slice(0,10)}} → {{r.head.slice(0,10)}}</code> · {{r.analysis.evidenceCompleteness}} evidence · Rules {{r.analysis.rulesetVersion}}</p>
        @for(limit of r.analysis.evidenceLimitations; track limit){<p class="alert warning">{{limit}}</p>}
        @for(f of r.analysis.findings; track $index){
          <article class="finding"><strong>{{f.title}} (+{{f.scoreContribution}})</strong>
            <p>{{f.explanation}}</p><p>{{f.recommendation}}</p>
            <details><summary>Affected files ({{f.affectedFiles.length}})</summary>
              <ul>@for(path of f.affectedFiles; track path){<li><code>{{path}}</code></li>}</ul>
            </details>
          </article>
        } @empty {<p>No findings in the available evidence.</p>}
        @if(r.history; as h){
          <h3>Review first</h3><p>Inspected {{h.inspected}} of {{h.sampled}} sampled commits at the starting revision. Large or unavailable file lists are excluded.</p>
          @for(file of h.hotspots; track file.path){<p><code>{{file.path}}</code> · flagged here and changed in {{file.touches}} inspected commits</p>}
          @empty {<p>No flagged files appeared in the inspected history.</p>}
          <h3>Related files to check</h3>
          @for(pair of h.related; track $index){<p><code>{{pair.path}}</code> changed alongside <code>{{pair.companion}}</code> in {{pair.together}} of {{pair.touches}} prior changes. Does the companion need updating?</p>}
          @empty {<p>No suggestions from the available sample.</p>}
        }
        @if(repositoryId()){
          <div class="controls"><label>Deployment outcome<select [(ngModel)]="outcome">
            <option value="HEALTHY">Healthy</option><option value="ROLLED_BACK">Rolled back</option>
            <option value="INCIDENT_OBSERVED">Incident observed</option></select></label>
            <button class="button secondary" [disabled]="busy()" (click)="save(r)">Record outcome</button></div>
        }
      }
      @if(repositoryId()){
        <button class="button secondary" [disabled]="busy()" (click)="loadOutcomes()">View recorded outcomes</button>
        @if(records(); as rows){
          @for(row of rows; track row.base + row.head){
            <details><summary>{{row.base.slice(0,8)}} → {{row.head.slice(0,8)}} · {{row.outcome.replaceAll('_',' ')}} · {{row.analysis.riskLevel}} {{row.analysis.score}}</summary>
            <p>Rules {{row.analysis.rulesetVersion}} · {{row.analysis.evidenceCompleteness}} evidence</p>
            @for(f of row.analysis.findings; track $index){<p>{{f.title}} · {{f.recommendation}}</p>}</details>
          } @empty {<p>No recorded outcomes yet.</p>}
        }
      }
    </details>
  `
})
export class ReleaseReviewComponent {
  readonly repositoryId = input<number>();
  readonly owner = input('');
  readonly repository = input('');
  readonly result = signal<Review|null>(null);
  readonly records = signal<Recorded[]|null>(null);
  readonly busy = signal(false);
  readonly message = signal('');
  private readonly http = inject(HttpClient);
  from = '';
  to = '';
  history = false;
  outcome = 'HEALTHY';

  private get url() {
    const base = environment.apiBaseUrl + '/github/';
    return this.repositoryId() ? base + 'repositories/' + this.repositoryId()
      : base + 'public/repositories/' + encodeURIComponent(this.owner()) + '/' + encodeURIComponent(this.repository());
  }

  compare() {
    this.result.set(null);
    this.begin();
    const params = {from: this.from.trim(), to: this.to.trim(), history: this.history};
    this.http.get<Review>(this.url + '/compare', {params}).pipe(finalize(() => this.busy.set(false)))
      .subscribe({next: value => this.result.set(value), error: e => this.failed(e)});
  }

  save(r: Review) {
    this.begin();
    this.http.put(this.url + '/outcomes/' + r.base + '/' + r.head, null, {params:{outcome:this.outcome}})
      .pipe(finalize(() => this.busy.set(false))).subscribe({next: () => {
        this.records.set(null);
        this.message.set('Deployment outcome saved.');
      }, error: e => this.failed(e)});
  }

  loadOutcomes() {
    this.begin();
    this.http.get<Recorded[]>(this.url + '/outcomes').pipe(finalize(() => this.busy.set(false)))
      .subscribe({next: rows => this.records.set(rows), error: e => this.failed(e)});
  }

  private begin() { this.busy.set(true); this.message.set(''); }
  private failed(e: HttpErrorResponse) { this.message.set(e.error?.message || 'Release request failed. Please try again.'); }
}
