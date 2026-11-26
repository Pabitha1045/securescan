package com.securescan.securescan.github;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public class MyRepositoryResponse {

    private Long id;
    private String name;

    @JsonProperty("full_name")
    private String fullName;

    @JsonProperty("html_url")
    private String htmlUrl;

    @JsonProperty("private")
    private boolean isPrivate;

    @JsonProperty("default_branch")
    private String defaultBranch;

    private String language;

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getFullName() { return fullName; }
    public String getHtmlUrl() { return htmlUrl; }
    public boolean isPrivate() { return isPrivate; }
    public String getDefaultBranch() { return defaultBranch; }
    public String getLanguage() { return language; }
}