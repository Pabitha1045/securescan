
package com.securescan.securescan.github;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public class GitHubFileResponse {

    private String name;
    private String path;
    private String content;
    private String encoding;

    @JsonProperty("download_url")
    private String downloadUrl;

    public String getName() {
        return name;
    }

    public String getPath() {
        return path;
    }

    public String getContent() {
        return content;
    }

    public String getEncoding() {
        return encoding;
    }

    public String getDownloadUrl() {
        return downloadUrl;
    }
}
