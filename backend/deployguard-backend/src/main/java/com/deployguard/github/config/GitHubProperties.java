package com.deployguard.github.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import org.springframework.util.StringUtils;

@ConfigurationProperties("deployguard.github")
public record GitHubProperties(
        String clientId,
        String clientSecret,
        String callbackUrl,
        String frontendSuccessUrl,
        String frontendFailureUrl,
        String encryptionKey,
        Duration oauthStateTtl,
        Duration connectTimeout,
        Duration readTimeout,
        String apiBaseUrl,
        String oauthBaseUrl,
        String scopes
) {
    public boolean oauthConfigured() {
        return StringUtils.hasText(clientId) && StringUtils.hasText(clientSecret);
    }
}
