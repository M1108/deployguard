package com.deployguard.analysis.rules;

import com.deployguard.analysis.engine.*;
import org.springframework.stereotype.Component;
import java.util.List;

@Component
public class SensitiveFileRiskRule implements RiskRule {
    public String id() { return "SENSITIVE_FILE"; }
    public List<Finding> evaluate(CommitAnalysisInput input) {
        List<String> files = input.files().stream().map(CommitAnalysisInput.ChangedFile::path)
                .filter(path -> RuleSupport.pathContains(path, ".env", "secret", "credential", "security", "auth", "private_key", "keystore"))
                .distinct().sorted().toList();
        if (files.isEmpty()) return List.of();
        return List.of(new Finding(id(), "SENSITIVE_PATH", "Sensitive files changed",
                "Paths associated with authentication, credentials, or security configuration changed.",
                "Verify access controls and ensure no secrets are committed.", Severity.HIGH, 15, files,
                "Matched sensitive path categories; file contents are not included."));
    }
}
