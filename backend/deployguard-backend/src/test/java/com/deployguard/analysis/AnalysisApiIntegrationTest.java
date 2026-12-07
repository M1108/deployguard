package com.deployguard.analysis;

import com.deployguard.common.exception.ExternalServiceException;
import com.deployguard.github.service.GitHubCommitService;
import com.deployguard.github.web.CommitDetailResponse;
import com.deployguard.github.web.CommitFileResponse;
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

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AnalysisApiIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate jdbc;
    @MockitoBean GitHubCommitService commits;

    @BeforeEach void clean() {
        jdbc.update("DELETE FROM analysis_finding_files");
        jdbc.update("DELETE FROM analysis_findings");
        jdbc.update("DELETE FROM analyses");
        jdbc.update("DELETE FROM github_oauth_states");
        jdbc.update("DELETE FROM github_connections");
        jdbc.update("DELETE FROM refresh_tokens");
        jdbc.update("DELETE FROM user_roles");
        jdbc.update("DELETE FROM users");
    }

    @Test void persistsReusesListsRerunsAndSummarizesAnalysis() throws Exception {
        String access=registerAndLogin("analyst","analyst@example.com");
        when(commits.commit(10,"abcdef1")).thenReturn(commit("COMPLETE"));
        String request=json.writeValueAsString(Map.of("repositoryId",10,"commitSha","abcdef1"));

        String created=mvc.perform(post("/api/v1/analyses").header("Authorization","Bearer "+access)
                        .contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.riskScore").value(50))
                .andExpect(jsonPath("$.rulesetVersion").value("1.0.0"))
                .andReturn().getResponse().getContentAsString();
        long id=json.readTree(created).get("id").asLong();
        mvc.perform(post("/api/v1/analyses").header("Authorization","Bearer "+access)
                        .contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isOk()).andExpect(jsonPath("$.reusedExisting").value(true));
        verify(commits,times(1)).commit(10,"abcdef1");

        mvc.perform(get("/api/v1/analyses").header("Authorization","Bearer "+access))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get("/api/v1/repositories/10/analyses").header("Authorization","Bearer "+access))
                .andExpect(jsonPath("$.content[0].id").value(id));
        mvc.perform(post("/api/v1/analyses/"+id+"/re-run").header("Authorization","Bearer "+access))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.id").isNumber());
        mvc.perform(get("/api/v1/analytics/summary").header("Authorization","Bearer "+access))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalAnalyses").value(2))
                .andExpect(jsonPath("$.byRiskLevel.HIGH").value(2));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM analyses",Long.class)).isEqualTo(2);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM analysis_findings",Long.class)).isPositive();
    }

    @Test void anotherUserCannotReadOrRerunAnalysis() throws Exception {
        String owner=registerAndLogin("owner2","owner2@example.com");
        when(commits.commit(10,"abcdef1")).thenReturn(commit("COMPLETE"));
        String body=mvc.perform(post("/api/v1/analyses").header("Authorization","Bearer "+owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"repositoryId\":10,\"commitSha\":\"abcdef1\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long id=json.readTree(body).get("id").asLong();
        String other=registerAndLogin("other2","other2@example.com");
        mvc.perform(get("/api/v1/analyses/"+id).header("Authorization","Bearer "+other)).andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/analyses/"+id+"/re-run").header("Authorization","Bearer "+other)).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/analyses").header("Authorization","Bearer "+other))
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test void upstreamFailureDoesNotCreateSuccessfulRecord() throws Exception {
        String access=registerAndLogin("failure","failure@example.com");
        when(commits.commit(10,"abcdef1")).thenThrow(new ExternalServiceException("GitHub unavailable"));
        mvc.perform(post("/api/v1/analyses").header("Authorization","Bearer "+access)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"repositoryId\":10,\"commitSha\":\"abcdef1\"}"))
                .andExpect(status().isBadGateway());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM analyses",Long.class)).isZero();
    }

    private CommitDetailResponse commit(String completeness) {
        return new CommitDetailResponse(10,"abcdef1","Change API","Dev",Instant.parse("2026-01-01T00:00:00Z"),List.of(),
                200,0,200,List.of(new CommitFileResponse("src/ApiController.java",null,"modified",200,0,200,
                "+password=\"suspected-secret-value\"",true,null)),completeness,List.of());
    }

    private String registerAndLogin(String username,String email) throws Exception {
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("username",username,"email",email,"password","StrongPass!123"))))
                .andExpect(status().isCreated());
        String body=mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email",email,"password","StrongPass!123"))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("accessToken").asText();
    }
}
