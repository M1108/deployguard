package com.deployguard.analysis.web;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
public record AnalysisRequest(@Min(1) long repositoryId,
                              @NotBlank @Pattern(regexp="^[0-9a-fA-F]{7,40}$") String commitSha) {}
