package com.deployguard.analysis.rules;

import com.deployguard.analysis.engine.*;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ChangeSizeRiskRule implements RiskRule {
    public String id() { return "CHANGE_SIZE"; }
    public List<Finding> evaluate(CommitAnalysisInput input) {
        int changes = input.totalChanges();
        int score = changes >= 1000 ? 25 : changes >= 500 ? 18 : changes >= 200 ? 12 : changes >= 50 ? 6 : 0;
        if (score == 0) return List.of();
        Severity severity = score >= 25 ? Severity.HIGH : score >= 12 ? Severity.MEDIUM : Severity.LOW;
        return List.of(new Finding(id(), "LARGE_CHANGE", "Large change set", changes + " changed lines increase review complexity.",
                "Split the change where practical and require focused review.", severity, score, RuleSupport.paths(input),
                "Changed lines: " + changes));
    }
}
