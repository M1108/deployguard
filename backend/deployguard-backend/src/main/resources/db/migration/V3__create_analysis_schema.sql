CREATE TABLE analyses (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    repository_id BIGINT NOT NULL,
    commit_sha VARCHAR(40) NOT NULL,
    risk_score INT NOT NULL,
    risk_level VARCHAR(20) NOT NULL,
    ruleset_version VARCHAR(30) NOT NULL,
    evidence_completeness VARCHAR(20) NOT NULL,
    evidence_limitations TEXT NULL,
    request_key CHAR(64) NOT NULL,
    analyzed_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_analyses_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT uk_analyses_request_key UNIQUE (request_key),
    CONSTRAINT ck_analyses_score CHECK (risk_score BETWEEN 0 AND 100)
);

CREATE INDEX idx_analyses_user_time ON analyses (user_id, analyzed_at);
CREATE INDEX idx_analyses_user_repo_time ON analyses (user_id, repository_id, analyzed_at);
CREATE INDEX idx_analyses_user_commit_ruleset ON analyses (user_id, repository_id, commit_sha, ruleset_version);

CREATE TABLE analysis_findings (
    id BIGINT NOT NULL AUTO_INCREMENT,
    analysis_id BIGINT NOT NULL,
    rule_id VARCHAR(60) NOT NULL,
    finding_code VARCHAR(80) NOT NULL,
    title VARCHAR(200) NOT NULL,
    explanation TEXT NOT NULL,
    recommendation TEXT NOT NULL,
    severity VARCHAR(20) NOT NULL,
    score_contribution INT NOT NULL,
    safe_evidence TEXT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_findings_analysis FOREIGN KEY (analysis_id) REFERENCES analyses (id) ON DELETE CASCADE,
    CONSTRAINT ck_finding_score CHECK (score_contribution BETWEEN 0 AND 100)
);

CREATE INDEX idx_findings_analysis ON analysis_findings (analysis_id);

CREATE TABLE analysis_finding_files (
    finding_id BIGINT NOT NULL,
    file_path VARCHAR(700) NOT NULL,
    PRIMARY KEY (finding_id, file_path),
    CONSTRAINT fk_finding_files_finding FOREIGN KEY (finding_id) REFERENCES analysis_findings (id) ON DELETE CASCADE
);
