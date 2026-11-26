
package com.securescan.securescan.github;

import java.util.Base64;
import java.util.List;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class GitHubService {

    private final RestClient restClient;

    public GitHubService(RestClient.Builder builder) {

        this.restClient = builder
                .baseUrl("https://api.github.com")
                .defaultHeader("Accept", "application/vnd.github+json")
                .defaultHeader("User-Agent", "SecureScan")
                .build();
    }

    // Get repository details
    public GitHubRepositoryResponse getRepository(
            String owner, String repo) {

        return restClient.get()
                .uri("/repos/{owner}/{repo}", owner, repo)
                .retrieve()
                .body(GitHubRepositoryResponse.class);
    }

    // Get and decode a file from GitHub
    public String getRepositoryFile(
            String owner, String repo, String path) {

        GitHubFileResponse response = restClient.get()
                .uri("/repos/{owner}/{repo}/contents/{path}",
                        owner, repo, path)
                .retrieve()
                .body(GitHubFileResponse.class);

        if (response == null || response.getContent() == null) {
            throw new RuntimeException("File content not found");
        }

        if (!"base64".equals(response.getEncoding())) {
            throw new RuntimeException("Unsupported file encoding");
        }

        String content = response.getContent().replaceAll("\\s", "");

        byte[] decoded = Base64.getDecoder().decode(content);

        return new String(
                decoded,
                java.nio.charset.StandardCharsets.UTF_8
        );
    }

    // Get repositories belonging to the logged-in GitHub user
    public List<MyRepositoryResponse> getMyRepositories(
            String accessToken) {

        return restClient.get()
                .uri("/user/repos?sort=updated&per_page=100")
                .header("Authorization", "Bearer " + accessToken)
                .retrieve()
                .body(
                    new ParameterizedTypeReference<List<MyRepositoryResponse>>() {}
                );
    }
}
