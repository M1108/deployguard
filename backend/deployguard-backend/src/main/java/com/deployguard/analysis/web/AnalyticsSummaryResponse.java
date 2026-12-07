package com.deployguard.analysis.web;
import java.util.Map;
public record AnalyticsSummaryResponse(long totalAnalyses,double averageRiskScore,Map<String,Long> byRiskLevel) {}
