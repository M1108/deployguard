package com.deployguard.analysis;

import com.deployguard.analysis.engine.*;
import com.deployguard.analysis.rules.*;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RiskAnalysisEngineTest {
    private final List<RiskRule> rules = List.of(new ChangeSizeRiskRule(), new SensitiveFileRiskRule(),
            new SecurityPatternRiskRule(), new DatabaseChangeRiskRule(), new ApiChangeRiskRule(),
            new TestChangeRiskRule(), new DependencyChangeRiskRule());
    private final RiskAnalysisEngine engine = new RiskAnalysisEngine(rules, new RiskScoreCalculator());

    @Test void changeSizeHasDocumentedBoundaries() {
        assertThat(score(new ChangeSizeRiskRule(), input(49, file("src/main/App.java", "+safe")))).isZero();
        assertThat(score(new ChangeSizeRiskRule(), input(50, file("src/main/App.java", "+safe")))).isEqualTo(6);
        assertThat(score(new ChangeSizeRiskRule(), input(200, file("src/main/App.java", "+safe")))).isEqualTo(12);
        assertThat(score(new ChangeSizeRiskRule(), input(500, file("src/main/App.java", "+safe")))).isEqualTo(18);
        assertThat(score(new ChangeSizeRiskRule(), input(1000, file("src/main/App.java", "+safe")))).isEqualTo(25);
    }

    @Test void sensitiveFileRuleMatchesPathsWithoutExposingContent() {
        Finding finding = new SensitiveFileRiskRule().evaluate(input(1, file("config/.env.production", "+SECRET=value"))).getFirst();
        assertThat(finding.scoreContribution()).isEqualTo(15);
        assertThat(finding.safeEvidence()).doesNotContain("value");
    }

    @Test void securityPatternRuleInspectsOnlyAddedLinesAndSuppressesMatchedSecret() {
        var input = input(1, file("src/App.java", "-password=\"oldsecret\"\n+password=\"new-secret-value\""));
        Finding finding = new SecurityPatternRiskRule().evaluate(input).getFirst();
        assertThat(finding.scoreContribution()).isEqualTo(20);
        assertThat(finding.safeEvidence()).doesNotContain("new-secret-value");
    }

    @Test void databaseRuleIsIndependent() { assertThat(score(new DatabaseChangeRiskRule(), input(1, file("db/migration/V3.sql", "+ALTER")))).isEqualTo(12); }
    @Test void apiRuleIsIndependent() { assertThat(score(new ApiChangeRiskRule(), input(1, file("src/ApiController.java", "+mapping")))).isEqualTo(10); }
    @Test void dependencyRuleIsIndependent() { assertThat(score(new DependencyChangeRiskRule(), input(1, file("pom.xml", "+dependency")))).isEqualTo(10); }

    @Test void testRuleUsesCarefulLanguageAndDoesNotClaimTestsAreAbsent() {
        Finding finding = new TestChangeRiskRule().evaluate(input(1, file("src/main/App.java", "+safe"))).getFirst();
        assertThat(finding.scoreContribution()).isEqualTo(8);
        assertThat(finding.explanation()).contains("does not mean tests do not exist");
        assertThat(new TestChangeRiskRule().evaluate(input(1, file("src/main/App.java", "+safe"),
                file("src/test/AppTest.java", "+test")))).isEmpty();
    }

    @Test void levelsFollowApprovedBoundaries() {
        assertThat(RiskLevel.fromScore(0)).isEqualTo(RiskLevel.LOW);
        assertThat(RiskLevel.fromScore(19)).isEqualTo(RiskLevel.LOW);
        assertThat(RiskLevel.fromScore(20)).isEqualTo(RiskLevel.MEDIUM);
        assertThat(RiskLevel.fromScore(40)).isEqualTo(RiskLevel.HIGH);
        assertThat(RiskLevel.fromScore(70)).isEqualTo(RiskLevel.CRITICAL);
        assertThat(RiskLevel.fromScore(100)).isEqualTo(RiskLevel.CRITICAL);
    }

    @Test void calculatorCapsAtOneHundredAndDuplicateFingerprintsDoNotInflateEngine() {
        Finding repeated = new Finding("X", "Y", "t", "e", "r", Severity.HIGH, 80, List.of("a"), "safe");
        RiskRule duplicates = new RiskRule() { public String id(){return "X";} public List<Finding> evaluate(CommitAnalysisInput i){return List.of(repeated,repeated);} };
        var result = new RiskAnalysisEngine(List.of(duplicates), new RiskScoreCalculator()).analyze(input(1, file("a", "+x")));
        assertThat(result.score()).isEqualTo(80);
        assertThat(new RiskScoreCalculator().calculate(List.of(repeated, repeated))).isEqualTo(100);
    }

    @Test void missingEvidenceIsExplicitAndNeverScoredAsSafeEvidence() {
        CommitAnalysisInput limited = new CommitAnalysisInput(1, "abcdef1", 1, 0,
                List.of(new CommitAnalysisInput.ChangedFile("binary.bin", null, "modified", 1, 0, null, false)),
                EvidenceCompleteness.LIMITED, List.of("Patch unavailable"));
        var result = engine.analyze(limited);
        assertThat(result.evidenceCompleteness()).isEqualTo(EvidenceCompleteness.LIMITED);
        assertThat(result.findings()).anyMatch(f -> f.code().equals("INCOMPLETE_EVIDENCE"));
    }

    @Test void repeatedExecutionIsDeterministic() {
        var input = input(600, file("src/ApiController.java", "+Runtime.getRuntime().exec(command)"), file("pom.xml", "+dependency"));
        assertThat(engine.analyze(input)).isEqualTo(engine.analyze(input));
        assertThat(engine.analyze(input).rulesetVersion()).isEqualTo("1.0.0");
    }

    private int score(RiskRule rule, CommitAnalysisInput input) {
        return rule.evaluate(input).stream().mapToInt(Finding::scoreContribution).sum();
    }
    private CommitAnalysisInput input(int changes, CommitAnalysisInput.ChangedFile... files) {
        return new CommitAnalysisInput(1, "abcdef1", changes, 0, List.of(files), EvidenceCompleteness.COMPLETE, List.of());
    }
    private CommitAnalysisInput.ChangedFile file(String path, String patch) {
        return new CommitAnalysisInput.ChangedFile(path, null, "modified", 1, 0, patch, patch != null);
    }
}
