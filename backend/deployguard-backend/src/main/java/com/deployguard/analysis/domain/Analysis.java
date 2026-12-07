package com.deployguard.analysis.domain;

import com.deployguard.analysis.engine.EvidenceCompleteness;
import com.deployguard.analysis.engine.RiskAnalysisResult;
import com.deployguard.analysis.engine.RiskLevel;
import com.deployguard.identity.domain.User;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
@Table(name = "analyses")
public class Analysis {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "user_id", nullable = false) private User user;
    @Column(name = "repository_id", nullable = false) private long repositoryId;
    @Column(name = "commit_sha", nullable = false, length = 40) private String commitSha;
    @Column(name = "risk_score", nullable = false) private int riskScore;
    @Enumerated(EnumType.STRING) @Column(name = "risk_level", nullable = false, length = 20) private RiskLevel riskLevel;
    @Column(name = "ruleset_version", nullable = false, length = 30) private String rulesetVersion;
    @Enumerated(EnumType.STRING) @Column(name = "evidence_completeness", nullable = false, length = 20) private EvidenceCompleteness evidenceCompleteness;
    @Column(name = "evidence_limitations", columnDefinition = "TEXT") private String evidenceLimitations;
    @Column(name = "request_key", nullable = false, unique = true, length = 64, columnDefinition = "CHAR(64)") private String requestKey;
    @Column(name = "analyzed_at", nullable = false, updatable = false) private Instant analyzedAt;
    @OneToMany(mappedBy = "analysis", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("id ASC") private List<AnalysisFinding> findings = new ArrayList<>();

    protected Analysis() {}
    public Analysis(User user, long repositoryId, String commitSha, RiskAnalysisResult result, String requestKey, Instant analyzedAt) {
        this.user=user; this.repositoryId=repositoryId; this.commitSha=commitSha; this.riskScore=result.score();
        this.riskLevel=result.riskLevel(); this.rulesetVersion=result.rulesetVersion();
        this.evidenceCompleteness=result.evidenceCompleteness(); this.evidenceLimitations=String.join("\n",result.evidenceLimitations());
        this.requestKey=requestKey; this.analyzedAt=analyzedAt;
        result.findings().forEach(finding -> findings.add(new AnalysisFinding(this, finding)));
    }
    public Long getId(){return id;} public User getUser(){return user;} public long getRepositoryId(){return repositoryId;}
    public String getCommitSha(){return commitSha;} public int getRiskScore(){return riskScore;} public RiskLevel getRiskLevel(){return riskLevel;}
    public String getRulesetVersion(){return rulesetVersion;} public EvidenceCompleteness getEvidenceCompleteness(){return evidenceCompleteness;}
    public List<String> getEvidenceLimitations(){return evidenceLimitations==null||evidenceLimitations.isBlank()?List.of():List.of(evidenceLimitations.split("\\n"));}
    public Instant getAnalyzedAt(){return analyzedAt;} public List<AnalysisFinding> getFindings(){return Collections.unmodifiableList(findings);}
}
