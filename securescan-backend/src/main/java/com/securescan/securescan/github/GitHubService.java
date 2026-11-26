
package com.securescan.securescan.github;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

import com.securescan.securescan.scanner.DependencyFileResponse;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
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

    // Get repository file without an access token
    public String getRepositoryFile(
            String owner, String repo, String path) {

        return getRepositoryFile(owner, repo, path, null);
    }

    // Get repository file with an access token
    public String getRepositoryFile(
            String owner,
            String repo,
            String path,
            String accessToken) {

        RestClient.RequestHeadersSpec<?> request = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/repos/{owner}/{repo}/contents/")
                        .path(path)
                        .build(owner, repo));

        if (accessToken != null && !accessToken.isBlank()) {
            request.header("Authorization", "Bearer " + accessToken);
        }

        GitHubFileResponse response = request.retrieve()
                .body(GitHubFileResponse.class);

        if (response == null || response.getContent() == null) {
            throw new RuntimeException("File content not found");
        }

        if (!"base64".equals(response.getEncoding())) {
            throw new RuntimeException("Unsupported file encoding");
        }

        String content = response.getContent().replaceAll("\\s", "");

        byte[] decoded = Base64.getDecoder().decode(content);

        return new String(decoded, StandardCharsets.UTF_8);
    }

    // Get repositories belonging to the authenticated GitHub user
    public List<MyRepositoryResponse> getMyRepositories(
            String accessToken) {

        List<MyRepositoryResponse> repositories = restClient.get()
                .uri("/user/repos?sort=updated&per_page=100")
                .header("Authorization", "Bearer " + accessToken)
                .retrieve()
                .body(new ParameterizedTypeReference<List<MyRepositoryResponse>>() {});

        return repositories != null
                ? repositories
                : new ArrayList<>();
    }

    // Discover dependency files in the repository root
    public List<DependencyFileResponse> discoverDependencyFiles(
            String owner,
            String repo,
            String branch,
            String accessToken) {

        List<DependencyFileResponse> detectedFiles = new ArrayList<>();

        String[] supportedFiles = {
                "requirements.txt",
                "req.txt",
                "pyproject.toml",
                "package.json",
                "package-lock.json",
                "pom.xml"
        };

        for (String file : supportedFiles) {
            try {
                restClient.get()
                        .uri("/repos/{owner}/{repo}/contents/{path}?ref={branch}",
                                owner, repo, file, branch)
                        .header("Authorization", "Bearer " + accessToken)
                        .retrieve()
                        .body(GitHubFileResponse.class);

                detectedFiles.add(new DependencyFileResponse(
                        file,
                        file,
                        identifyEcosystem(file)
                ));

            } catch (HttpClientErrorException.NotFound exception) {
                // File does not exist in the repository root.
            }
        }

        return detectedFiles;
    }

    // Identify package ecosystem
    private String identifyEcosystem(String fileName) {

        if (fileName.equals("requirements.txt")
                || fileName.equals("req.txt")
                || fileName.equals("pyproject.toml")) {

            return "PYTHON";
        }

        if (fileName.equals("package.json")
                || fileName.equals("package-lock.json")) {

            return "NPM";
        }

        if (fileName.equals("pom.xml")) {
            return "MAVEN";
        }

        return "UNKNOWN";
    }
}
