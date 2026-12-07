package com.deployguard.analysis.engine;

import java.util.List;

public record RiskAnalysisResult(int score, RiskLevel riskLevel, String rulesetVersion,
                                 EvidenceCompleteness evidenceCompleteness,
                                 List<String> evidenceLimitations, List<Finding> findings) {}
