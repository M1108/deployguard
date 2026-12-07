package com.deployguard.github;

import com.deployguard.github.client.GitHubAccountResponse;
import com.deployguard.github.client.GitHubApiClient;
import com.deployguard.github.client.GitHubTokenResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.util.UriComponentsBuilder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class GitHubOAuthIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired JdbcTemplate jdbc;
    @MockitoBean GitHubApiClient gitHubApiClient;

    @BeforeEach
    void cleanData() {
        jdbc.update("DELETE FROM github_oauth_states");
        jdbc.update("DELETE FROM github_connections");
        jdbc.update("DELETE FROM refresh_tokens");
        jdbc.update("DELETE FROM user_roles");
        jdbc.update("DELETE FROM users");
    }

    @Test
    void createsValidStateCompletesCallbackRejectsReplayAndDisconnects() throws Exception {
        String access = registerAndLogin("first", "first@example.com");
        String state = beginConnection(access);
        when(gitHubApiClient.exchangeCode("valid-code"))
                .thenReturn(new GitHubTokenResponse("github-token", "repo,read:user", "bearer", null, null));
        when(gitHubApiClient.currentAccount("github-token"))
                .thenReturn(new GitHubAccountResponse(42, "octocat", "https://github.com/octocat"));

        mvc.perform(get("/api/v1/github/callback").param("code", "valid-code").param("state", state))
                .andExpect(status().isFound());
        mvc.perform(get("/api/v1/github/connection").header("Authorization", "Bearer " + access))
                .andExpect(status().isOk()).andExpect(jsonPath("$.connected").value(true))
                .andExpect(jsonPath("$.username").value("octocat"));
        assertThat(jdbc.queryForObject("SELECT encrypted_access_token FROM github_connections", String.class))
                .doesNotContain("github-token");

        mvc.perform(get("/api/v1/github/callback").param("code", "valid-code").param("state", state))
                .andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/v1/github/connection").header("Authorization", "Bearer " + access))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/github/connection").header("Authorization", "Bearer " + access))
                .andExpect(jsonPath("$.connected").value(false));
    }

    @Test
    void denialConsumesState() throws Exception {
        String access = registerAndLogin("denied", "denied@example.com");
        String state = beginConnection(access);
        mvc.perform(get("/api/v1/github/callback").param("error", "access_denied").param("state", state))
                .andExpect(status().isFound());
        mvc.perform(get("/api/v1/github/callback").param("error", "access_denied").param("state", state))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void connectionStatusIsScopedToAuthenticatedUser() throws Exception {
        String first = registerAndLogin("owner", "owner@example.com");
        String state = beginConnection(first);
        when(gitHubApiClient.exchangeCode("code"))
                .thenReturn(new GitHubTokenResponse("token", "repo", "bearer", null, null));
        when(gitHubApiClient.currentAccount("token"))
                .thenReturn(new GitHubAccountResponse(7, "owner-gh", "https://github.com/owner-gh"));
        mvc.perform(get("/api/v1/github/callback").param("code", "code").param("state", state))
                .andExpect(status().isFound());

        String second = registerAndLogin("other", "other@example.com");
        mvc.perform(get("/api/v1/github/connection").header("Authorization", "Bearer " + second))
                .andExpect(status().isOk()).andExpect(jsonPath("$.connected").value(false));
    }

    private String beginConnection(String accessToken) throws Exception {
        String body = mvc.perform(get("/api/v1/github/connect")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String location = objectMapper.readTree(body).get("authorizationUrl").asText();
        String state = UriComponentsBuilder.fromUriString(location).build().getQueryParams().getFirst("state");
        assertThat(state).isNotBlank();
        return state;
    }

    private String registerAndLogin(String username, String email) throws Exception {
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.Map.of(
                                "username", username, "email", email, "password", "StrongPass!123"))))
                .andExpect(status().isCreated());
        String body = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.Map.of(
                                "email", email, "password", "StrongPass!123"))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        JsonNode response = objectMapper.readTree(body);
        return response.get("accessToken").asText();
    }
}
