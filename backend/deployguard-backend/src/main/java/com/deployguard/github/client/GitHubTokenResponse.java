package com.deployguard.github.client;

import com.fasterxml.jackson.annotation.JsonProperty;

public record GitHubTokenResponse(
        @JsonProperty("access_token") String accessToken,
        @JsonProperty("scope") String scope,
        @JsonProperty("token_type") String tokenType,
        String error,
        @JsonProperty("error_description") String errorDescription
) {
}
