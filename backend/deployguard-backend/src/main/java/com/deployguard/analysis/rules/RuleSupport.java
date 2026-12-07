package com.deployguard.analysis.rules;

import com.deployguard.analysis.engine.CommitAnalysisInput;

import java.util.List;
import java.util.Locale;

final class RuleSupport {
    private RuleSupport() {}
    static List<String> paths(CommitAnalysisInput input) {
        return input.files().stream().map(CommitAnalysisInput.ChangedFile::path).distinct().sorted().toList();
    }
    static boolean pathContains(String path, String... values) {
        String lower = path.toLowerCase(Locale.ROOT).replace('\\', '/');
        for (String value : values) if (lower.contains(value)) return true;
        return false;
    }
    static String addedLines(String patch) {
        if (patch == null) return "";
        return patch.lines().filter(line -> line.startsWith("+") && !line.startsWith("+++"))
                .map(line -> line.substring(1)).reduce("", (a, b) -> a + "\n" + b);
    }
}
