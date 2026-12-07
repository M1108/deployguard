package com.deployguard.analysis.engine;

import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;

@Service
public class RiskAnalysisEngine {
    public static final String RULESET_VERSION = "1.0.0";
    private final List<RiskRule> rules;
    private final RiskScoreCalculator calculator;

    public RiskAnalysisEngine(List<RiskRule> rules, RiskScoreCalculator calculator) {
        this.rules = rules.stream().sorted(Comparator.comparing(RiskRule::id)).toList();
        this.calculator = calculator;
    }

    public RiskAnalysisResult analyze(CommitAnalysisInput input) {
        LinkedHashMap<String, Finding> unique = new LinkedHashMap<>();
        rules.stream().flatMap(rule -> rule.evaluate(input).stream())
                .sorted(Comparator.comparing(Finding::ruleId).thenComparing(Finding::code)
                        .thenComparing(finding -> String.join(",", finding.affectedFiles())))
                .forEach(finding -> unique.putIfAbsent(finding.fingerprint(), finding));
        if (input.evidenceCompleteness() != EvidenceCompleteness.COMPLETE) {
            Finding limitation = new Finding("EVIDENCE", "INCOMPLETE_EVIDENCE", "Analysis evidence is incomplete",
                    "One or more file patches could not be inspected; absence of a finding is not evidence of safety.",
                    "Review unavailable or truncated files manually before deployment.", Severity.INFO, 0, List.of(),
                    "Evidence status: " + input.evidenceCompleteness());
            unique.put(limitation.fingerprint(), limitation);
        }
        List<Finding> findings = List.copyOf(unique.values());
        int score = calculator.calculate(findings);
        return new RiskAnalysisResult(score, RiskLevel.fromScore(score), RULESET_VERSION,
                input.evidenceCompleteness(), input.evidenceLimitations(), findings);
    }
}
