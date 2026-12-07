CREATE TABLE github_connections (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    github_account_id BIGINT NOT NULL,
    github_username VARCHAR(100) NOT NULL,
    github_profile_url VARCHAR(500) NOT NULL,
    encrypted_access_token TEXT NOT NULL,
    scopes VARCHAR(500) NOT NULL,
    status VARCHAR(20) NOT NULL,
    connected_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_github_connections_user UNIQUE (user_id),
    CONSTRAINT uk_github_connections_account UNIQUE (github_account_id),
    CONSTRAINT fk_github_connections_user FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE INDEX idx_github_connections_status ON github_connections (status);

CREATE TABLE github_oauth_states (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    state_hash CHAR(64) NOT NULL,
    expires_at TIMESTAMP(6) NOT NULL,
    consumed_at TIMESTAMP(6) NULL,
    created_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_github_oauth_states_hash UNIQUE (state_hash),
    CONSTRAINT fk_github_oauth_states_user FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE INDEX idx_github_oauth_states_user ON github_oauth_states (user_id);
CREATE INDEX idx_github_oauth_states_expiry ON github_oauth_states (expires_at);
