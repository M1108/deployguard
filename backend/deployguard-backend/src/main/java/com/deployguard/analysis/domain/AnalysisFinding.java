package com.deployguard.analysis.domain;

import com.deployguard.analysis.engine.Finding;
import com.deployguard.analysis.engine.Severity;
import jakarta.persistence.*;

import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "analysis_findings")
public class AnalysisFinding {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "analysis_id", nullable = false) private Analysis analysis;
    @Column(name = "rule_id", nullable = false, length = 60) private String ruleId;
    @Column(name = "finding_code", nullable = false, length = 80) private String code;
    @Column(nullable = false, length = 200) private String title;
    @Column(nullable = false, columnDefinition = "TEXT") private String explanation;
    @Column(nullable = false, columnDefinition = "TEXT") private String recommendation;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private Severity severity;
    @Column(name = "score_contribution", nullable = false) private int scoreContribution;
    @Column(name = "safe_evidence", columnDefinition = "TEXT") private String safeEvidence;
    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "analysis_finding_files", joinColumns = @JoinColumn(name = "finding_id"))
    @Column(name = "file_path", nullable = false, length = 700)
    private Set<String> affectedFiles = new LinkedHashSet<>();

    protected AnalysisFinding() {}
    AnalysisFinding(Analysis analysis, Finding finding) {
        this.analysis=analysis; this.ruleId=finding.ruleId(); this.code=finding.code(); this.title=finding.title();
        this.explanation=finding.explanation(); this.recommendation=finding.recommendation(); this.severity=finding.severity();
        this.scoreContribution=finding.scoreContribution(); this.safeEvidence=finding.safeEvidence(); this.affectedFiles.addAll(finding.affectedFiles());
    }
    public Long getId(){return id;} public String getRuleId(){return ruleId;} public String getCode(){return code;} public String getTitle(){return title;}
    public String getExplanation(){return explanation;} public String getRecommendation(){return recommendation;} public Severity getSeverity(){return severity;}
    public int getScoreContribution(){return scoreContribution;} public String getSafeEvidence(){return safeEvidence;} public Set<String> getAffectedFiles(){return Set.copyOf(affectedFiles);}
}
