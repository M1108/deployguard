package com.deployguard.github.web;

import com.deployguard.github.service.ReleaseReviewService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.constraints.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/github")
@Validated
public class ReleaseReviewController {
    private static final String REF = "[A-Za-z0-9][A-Za-z0-9_./-]{0,127}";
    private final ReleaseReviewService service;
    private final JdbcTemplate db;
    private final ObjectMapper json;

    public ReleaseReviewController(ReleaseReviewService service, JdbcTemplate db, ObjectMapper json) {
        this.service = service;
        this.db = db;
        this.json = json;
    }

    @GetMapping("/public/repositories/{owner}/{name}/compare")
    public ReleaseReviewService.Review compare(@PathVariable @Pattern(regexp="[A-Za-z0-9-]{1,39}") String owner,
            @PathVariable @Pattern(regexp="[A-Za-z0-9][A-Za-z0-9._-]{0,99}") String name,
            @RequestParam @Pattern(regexp=REF) String from, @RequestParam @Pattern(regexp=REF) String to,
            @RequestParam(defaultValue="false") boolean history) {
        return service.review(service.publicAccess(owner, name), from, to, history);
    }

    @GetMapping("/repositories/{id}/compare")
    public ReleaseReviewService.Review ownerCompare(@PathVariable @Positive long id,
            @RequestParam @Pattern(regexp=REF) String from, @RequestParam @Pattern(regexp=REF) String to,
            @RequestParam(defaultValue="false") boolean history) {
        return service.review(service.ownerAccess(id), from, to, history);
    }

    public enum Outcome { HEALTHY, ROLLED_BACK, INCIDENT_OBSERVED }
    public record Recorded(String base, String head, String outcome, com.fasterxml.jackson.databind.JsonNode analysis) {}

    @PutMapping("/repositories/{id}/outcomes/{base}/{head}")
    public void record(@PathVariable @Positive long id, @PathVariable @Pattern(regexp="[a-f0-9]{40}") String base,
            @PathVariable @Pattern(regexp="[a-f0-9]{40}") String head, @RequestParam Outcome outcome)
            throws com.fasterxml.jackson.core.JsonProcessingException {
        var access = service.ownerAccess(id);
        var review = service.review(access, base, head, false);
        db.update("""
                INSERT INTO release_outcomes(user_id,repository_id,base_sha,head_sha,outcome,analysis_json)
                VALUES (?,?,?,?,?,?) ON DUPLICATE KEY UPDATE outcome=?
                """, access.userId(), id, base, head, outcome.name(), json.writeValueAsString(review.analysis()), outcome.name());
    }

    @GetMapping("/repositories/{id}/outcomes")
    public List<Recorded> outcomes(@PathVariable @Positive long id) {
        var access = service.ownerAccess(id);
        return db.query("""
                SELECT base_sha,head_sha,outcome,analysis_json FROM release_outcomes
                WHERE user_id=? AND repository_id=? ORDER BY head_sha,base_sha
                """, (rs,i) -> {
            try {
                return new Recorded(rs.getString(1),rs.getString(2),rs.getString(3),json.readTree(rs.getString(4)));
            } catch (com.fasterxml.jackson.core.JsonProcessingException ex) {
                throw new java.sql.SQLException("Invalid stored release analysis", ex);
            }
        }, access.userId(), id);
    }
}
