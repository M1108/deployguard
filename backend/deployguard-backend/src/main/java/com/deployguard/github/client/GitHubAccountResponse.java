package com.deployguard.github.client;

import com.fasterxml.jackson.annotation.JsonProperty;

public record GitHubAccountResponse(long id, String login, @JsonProperty("html_url") String profileUrl) {
}
