package com.securescan.securescan.github;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public class GitHubRepositoryResponse {

    @JsonProperty("full_name")
    public String fullName;

    @JsonProperty("html_url")
    public String htmlUrl;

    public String description;

    @JsonProperty("default_branch")
    public String defaultBranch;

    public String language;

    @JsonProperty("stargazers_count")
    public int stars;

    @JsonProperty("private")
    public boolean isPrivate;
}