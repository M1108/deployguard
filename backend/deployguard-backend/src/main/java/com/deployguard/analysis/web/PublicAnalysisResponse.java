package com.deployguard.analysis.web;

import com.deployguard.analysis.engine.*;
import java.util.List;

public record PublicAnalysisResponse(int riskScore, RiskLevel riskLevel, String rulesetVersion,
                                     EvidenceCompleteness evidenceCompleteness, List<String> evidenceLimitations,
                                     List<Finding> findings, boolean persisted, boolean ownershipVerified) {
    public static PublicAnalysisResponse from(RiskAnalysisResult result) {
        return new PublicAnalysisResponse(result.score(), result.riskLevel(), result.rulesetVersion(),
                result.evidenceCompleteness(), result.evidenceLimitations(), result.findings(), false, false);
    }
}
