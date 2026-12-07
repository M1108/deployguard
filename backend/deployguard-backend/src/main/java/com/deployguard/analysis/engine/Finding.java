package com.deployguard.analysis.engine;

import java.util.List;

public record Finding(
        String ruleId, String code, String title, String explanation, String recommendation,
        Severity severity, int scoreContribution, List<String> affectedFiles, String safeEvidence
) {
    public Finding {
        affectedFiles = affectedFiles == null ? List.of() : affectedFiles.stream().distinct().sorted().toList();
        if (scoreContribution < 0) throw new IllegalArgumentException("Score contribution cannot be negative");
    }

    public String fingerprint() {
        return ruleId + "|" + code + "|" + String.join(",", affectedFiles);
    }
}
