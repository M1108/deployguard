package com.deployguard.analysis.web;
import com.deployguard.analysis.domain.Analysis;
import com.deployguard.analysis.engine.EvidenceCompleteness;
import com.deployguard.analysis.engine.RiskLevel;
import java.time.Instant;
import java.util.List;
public record AnalysisResponse(long id,long repositoryId,String commitSha,int riskScore,RiskLevel riskLevel,
                               String rulesetVersion,EvidenceCompleteness evidenceCompleteness,List<String> evidenceLimitations,
                               Instant analyzedAt,List<FindingResponse> findings,boolean reusedExisting){
    public static AnalysisResponse from(Analysis a,boolean reused){return new AnalysisResponse(a.getId(),a.getRepositoryId(),a.getCommitSha(),
            a.getRiskScore(),a.getRiskLevel(),a.getRulesetVersion(),a.getEvidenceCompleteness(),a.getEvidenceLimitations(),a.getAnalyzedAt(),
            a.getFindings().stream().map(FindingResponse::from).toList(),reused);}
}
