package com.deployguard.github;

import com.deployguard.github.config.GitHubProperties;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class GitHubPropertiesTest {

    @Test
    void requiresBothOAuthCredentials() {
        assertThat(properties("", "").oauthConfigured()).isFalse();
        assertThat(properties("client", "").oauthConfigured()).isFalse();
        assertThat(properties("", "secret").oauthConfigured()).isFalse();
        assertThat(properties("client", "secret").oauthConfigured()).isTrue();
    }

    private GitHubProperties properties(String clientId, String clientSecret) {
        return new GitHubProperties(clientId, clientSecret, "callback", "success", "failure", "key",
                Duration.ofMinutes(10), Duration.ofSeconds(5), Duration.ofSeconds(10),
                "https://api.github.com", "https://github.com", "read:user,repo");
    }
}
