CREATE TABLE release_outcomes (
    user_id BIGINT NOT NULL,
    repository_id BIGINT NOT NULL,
    base_sha CHAR(40) NOT NULL,
    head_sha CHAR(40) NOT NULL,
    outcome VARCHAR(24) NOT NULL,
    analysis_json MEDIUMTEXT NOT NULL,
    PRIMARY KEY (user_id, repository_id, base_sha, head_sha),
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);
