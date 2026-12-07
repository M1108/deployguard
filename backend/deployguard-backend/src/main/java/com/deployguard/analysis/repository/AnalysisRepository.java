package com.deployguard.analysis.repository;

import com.deployguard.analysis.domain.Analysis;
import com.deployguard.analysis.engine.RiskLevel;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface AnalysisRepository extends JpaRepository<Analysis, Long> {
    Optional<Analysis> findFirstByUserIdAndRepositoryIdAndCommitShaAndRulesetVersionOrderByAnalyzedAtDesc(
            long userId, long repositoryId, String commitSha, String rulesetVersion);
    @EntityGraph(attributePaths = {"findings", "findings.affectedFiles"})
    Optional<Analysis> findByIdAndUserId(long id, long userId);
    Page<Analysis> findByUserId(long userId, Pageable pageable);
    Page<Analysis> findByUserIdAndRiskLevel(long userId, RiskLevel riskLevel, Pageable pageable);
    Page<Analysis> findByUserIdAndRepositoryId(long userId, long repositoryId, Pageable pageable);
    Page<Analysis> findByUserIdAndRepositoryIdAndRiskLevel(long userId, long repositoryId, RiskLevel riskLevel, Pageable pageable);
    long countByUserId(long userId);
    long countByUserIdAndRiskLevel(long userId, RiskLevel riskLevel);
    @Query("select coalesce(avg(a.riskScore), 0) from Analysis a where a.user.id = :userId")
    double averageScoreByUserId(long userId);
}
