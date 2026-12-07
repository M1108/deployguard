export type RiskLevel = 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
export type EvidenceCompleteness = 'COMPLETE' | 'LIMITED' | 'UNAVAILABLE';
export type Severity = 'INFO' | 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
export interface User { id:number; username:string; email:string; roles:string[]; createdAt:string; }
export interface AuthResponse { accessToken:string; tokenType:string; accessTokenExpiresAt:string; refreshToken:string; refreshTokenExpiresAt:string; user:User; }
export interface ApiError { status:number; code:string; message:string; validationErrors?:Record<string,string>; }
export interface Page<T> { content:T[]; page:number; size:number; totalElements:number; totalPages:number; }
export interface GitHubConnection { connected:boolean; username:string|null; profileUrl:string|null; status:string; connectedAt:string|null; }
export interface GitHubAuthorization { authorizationUrl:string; }
export interface Repository { repositoryId:number; owner:string; name:string; fullName:string; description:string|null; visibility:'public'|'private'; defaultBranch:string; language:string|null; url:string; fork:boolean; archived:boolean; updatedAt:string; }
export interface CommitSummary { sha:string; message:string; author:string|null; timestamp:string|null; parents:string[]; }
export interface CommitFile { path:string; previousPath:string|null; status:string; additions:number; deletions:number; changes:number; patch:string|null; patchAvailable:boolean; evidenceNote:string|null; }
export interface CommitDetail { repositoryId:number; sha:string; message:string; author:string|null; timestamp:string|null; parents:string[]; additions:number; deletions:number; totalChanges:number; files:CommitFile[]; evidenceCompleteness:EvidenceCompleteness; evidenceLimitations:string[]; }
export interface Finding { ruleId:string; code:string; title:string; explanation:string; recommendation:string; severity:Severity; scoreContribution:number; affectedFiles:string[]; safeEvidence:string; }
export interface AnalysisSummary { id:number; repositoryId:number; commitSha:string; riskScore:number; riskLevel:RiskLevel; rulesetVersion:string; evidenceCompleteness:EvidenceCompleteness; analyzedAt:string; }
export interface Analysis extends AnalysisSummary { evidenceLimitations:string[]; findings:Finding[]; reusedExisting:boolean; }
export interface PublicAnalysis { riskScore:number; riskLevel:RiskLevel; rulesetVersion:string; evidenceCompleteness:EvidenceCompleteness; evidenceLimitations:string[]; findings:Finding[]; persisted:false; ownershipVerified:false; }
export interface AnalyticsSummary { totalAnalyses:number; averageRiskScore:number; byRiskLevel:Record<RiskLevel,number>; }
