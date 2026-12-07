package com.deployguard.analysis.service;

import com.deployguard.analysis.domain.Analysis;
import com.deployguard.analysis.engine.*;
import com.deployguard.analysis.repository.AnalysisRepository;
import com.deployguard.analysis.web.*;
import com.deployguard.common.exception.NotFoundException;
import com.deployguard.common.security.HashingService;
import com.deployguard.github.service.GitHubCommitService;
import com.deployguard.github.web.CommitDetailResponse;
import com.deployguard.github.web.PagedResponse;
import com.deployguard.identity.repository.UserRepository;
import com.deployguard.identity.security.CurrentUserService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class AnalysisService {
    private final AnalysisRepository analyses;
    private final UserRepository users;
    private final CurrentUserService currentUser;
    private final GitHubCommitService commits;
    private final RiskAnalysisEngine engine;
    private final HashingService hashing;
    private final Clock clock;

    public AnalysisService(AnalysisRepository analyses, UserRepository users, CurrentUserService currentUser,
                           GitHubCommitService commits, RiskAnalysisEngine engine, HashingService hashing, Clock clock) {
        this.analyses=analyses; this.users=users; this.currentUser=currentUser; this.commits=commits;
        this.engine=engine; this.hashing=hashing; this.clock=clock;
    }

    public ExecutionResult execute(AnalysisRequest request) {
        long userId=currentUser.requireUserId();
        String sha=request.commitSha().toLowerCase(Locale.ROOT);
        var existing=analyses.findFirstByUserIdAndRepositoryIdAndCommitShaAndRulesetVersionOrderByAnalyzedAtDesc(
                userId,request.repositoryId(),sha,RiskAnalysisEngine.RULESET_VERSION);
        if(existing.isPresent()) {
            Analysis detailed=analyses.findByIdAndUserId(existing.get().getId(),userId).orElseThrow();
            return new ExecutionResult(AnalysisResponse.from(detailed,true),true);
        }
        String requestKey=hashing.sha256(userId+":"+request.repositoryId()+":"+sha+":"+RiskAnalysisEngine.RULESET_VERSION);
        return persistNew(userId,request.repositoryId(),sha,requestKey,false);
    }

    public AnalysisResponse rerun(long analysisId) {
        long userId=currentUser.requireUserId();
        Analysis original=analyses.findByIdAndUserId(analysisId,userId)
                .orElseThrow(()->new NotFoundException("Analysis not found"));
        String requestKey=hashing.sha256(userId+":"+original.getRepositoryId()+":"+original.getCommitSha()+":"+UUID.randomUUID());
        return persistNew(userId,original.getRepositoryId(),original.getCommitSha(),requestKey,false).response();
    }

    private ExecutionResult persistNew(long userId,long repositoryId,String sha,String requestKey,boolean reused) {
        CommitDetailResponse commit=commits.commit(repositoryId,sha);
        CommitAnalysisInput input=new CommitAnalysisInput(repositoryId,commit.sha(),commit.additions(),commit.deletions(),
                commit.files().stream().map(file->new CommitAnalysisInput.ChangedFile(file.path(),file.previousPath(),file.status(),
                        file.additions(),file.deletions(),file.patch(),file.patchAvailable())).toList(),
                EvidenceCompleteness.valueOf(commit.evidenceCompleteness()),commit.evidenceLimitations());
        RiskAnalysisResult result=engine.analyze(input);
        var user=users.findById(userId).orElseThrow(()->new NotFoundException("User not found"));
        try {
            Analysis saved=analyses.saveAndFlush(new Analysis(user,repositoryId,commit.sha().toLowerCase(Locale.ROOT),result,requestKey,Instant.now(clock)));
            return new ExecutionResult(AnalysisResponse.from(saved,reused),reused);
        } catch(DataIntegrityViolationException conflict) {
            Analysis existingSummary=analyses.findFirstByUserIdAndRepositoryIdAndCommitShaAndRulesetVersionOrderByAnalyzedAtDesc(
                    userId,repositoryId,sha,RiskAnalysisEngine.RULESET_VERSION).orElseThrow(()->conflict);
            Analysis existing=analyses.findByIdAndUserId(existingSummary.getId(),userId).orElseThrow(()->conflict);
            return new ExecutionResult(AnalysisResponse.from(existing,true),true);
        }
    }

    public AnalysisResponse get(long id) {
        return analyses.findByIdAndUserId(id,currentUser.requireUserId()).map(a->AnalysisResponse.from(a,false))
                .orElseThrow(()->new NotFoundException("Analysis not found"));
    }

    public PagedResponse<AnalysisSummaryResponse> history(Long repositoryId,RiskLevel level,int page,int size) {
        long userId=currentUser.requireUserId();
        var pageable=PageRequest.of(page,size,Sort.by(Sort.Direction.DESC,"analyzedAt","id"));
        Page<Analysis> result;
        if(repositoryId==null) result=level==null?analyses.findByUserId(userId,pageable):analyses.findByUserIdAndRiskLevel(userId,level,pageable);
        else result=level==null?analyses.findByUserIdAndRepositoryId(userId,repositoryId,pageable):
                analyses.findByUserIdAndRepositoryIdAndRiskLevel(userId,repositoryId,level,pageable);
        return new PagedResponse<>(result.getContent().stream().map(AnalysisSummaryResponse::from).toList(),page,size,
                result.getTotalElements(),result.getTotalPages());
    }

    public AnalyticsSummaryResponse summary() {
        long userId=currentUser.requireUserId();
        Map<String,Long> counts=new java.util.LinkedHashMap<>();
        for(RiskLevel level:RiskLevel.values()) counts.put(level.name(),analyses.countByUserIdAndRiskLevel(userId,level));
        return new AnalyticsSummaryResponse(analyses.countByUserId(userId),analyses.averageScoreByUserId(userId),Map.copyOf(counts));
    }

    public record ExecutionResult(AnalysisResponse response,boolean reusedExisting) {}
}
