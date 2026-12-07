package com.deployguard.analysis.rules;

import com.deployguard.analysis.engine.*;
import org.springframework.stereotype.Component;
import java.util.*;
import java.util.regex.Pattern;

@Component
public class SecurityPatternRiskRule implements RiskRule {
    private static final Map<String, Pattern> PATTERNS = Map.of(
            "DYNAMIC_EXECUTION", Pattern.compile("\\b(eval|Runtime\\.getRuntime\\(\\)\\.exec|ProcessBuilder)\\b"),
            "DISABLED_SECURITY", Pattern.compile("(csrf\\([^)]*disable|permitAll\\(\\)|verify\\s*=\\s*false)", Pattern.CASE_INSENSITIVE),
            "POSSIBLE_EMBEDDED_SECRET", Pattern.compile("(?i)\\b(password|api[_-]?key|secret)\\s*[=:]\\s*[\"'][^\"']{8,}[\"']")
    );
    public String id() { return "SECURITY_PATTERN"; }
    public List<Finding> evaluate(CommitAnalysisInput input) {
        List<Finding> findings = new ArrayList<>();
        PATTERNS.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(entry -> {
            List<String> files = input.files().stream().filter(CommitAnalysisInput.ChangedFile::patchAvailable)
                    .filter(file -> entry.getValue().matcher(RuleSupport.addedLines(file.patch())).find())
                    .map(CommitAnalysisInput.ChangedFile::path).distinct().sorted().toList();
            if (!files.isEmpty()) findings.add(new Finding(id(), entry.getKey(), "Security-sensitive pattern added",
                    "A conservative security pattern matched added lines.",
                    "Inspect the affected code and confirm the behavior is intentional and safely configured.",
                    Severity.HIGH, 20, files, "Pattern category: " + entry.getKey() + "; matching text is suppressed."));
        });
        return findings;
    }
}
