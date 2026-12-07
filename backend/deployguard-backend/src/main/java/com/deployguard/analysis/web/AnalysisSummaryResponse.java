package com.deployguard.analysis.web;
import com.deployguard.analysis.domain.Analysis;
import com.deployguard.analysis.engine.EvidenceCompleteness;
import com.deployguard.analysis.engine.RiskLevel;
import java.time.Instant;
public record AnalysisSummaryResponse(long id,long repositoryId,String commitSha,int riskScore,RiskLevel riskLevel,
                                      String rulesetVersion,EvidenceCompleteness evidenceCompleteness,Instant analyzedAt){
    public static AnalysisSummaryResponse from(Analysis a){return new AnalysisSummaryResponse(a.getId(),a.getRepositoryId(),a.getCommitSha(),
            a.getRiskScore(),a.getRiskLevel(),a.getRulesetVersion(),a.getEvidenceCompleteness(),a.getAnalyzedAt());}
}
