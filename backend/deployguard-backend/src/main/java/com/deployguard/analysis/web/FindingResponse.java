package com.deployguard.analysis.web;
import com.deployguard.analysis.domain.AnalysisFinding;
import com.deployguard.analysis.engine.Severity;
import java.util.List;
public record FindingResponse(String ruleId,String code,String title,String explanation,String recommendation,
                              Severity severity,int scoreContribution,List<String> affectedFiles,String safeEvidence){
    static FindingResponse from(AnalysisFinding f){return new FindingResponse(f.getRuleId(),f.getCode(),f.getTitle(),f.getExplanation(),
            f.getRecommendation(),f.getSeverity(),f.getScoreContribution(),f.getAffectedFiles().stream().sorted().toList(),f.getSafeEvidence());}
}
