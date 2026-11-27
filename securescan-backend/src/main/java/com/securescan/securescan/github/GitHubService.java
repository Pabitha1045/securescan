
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
    private final GitHubAppService gitHubAppService;

    public GitHubService(
            RestClient.Builder builder,
            GitHubAppService gitHubAppService) {

        this.gitHubAppService = gitHubAppService;

        this.restClient = builder
                .baseUrl("https://api.github.com")
                .defaultHeader("Accept", "application/vnd.github+json")
                .defaultHeader("X-GitHub-Api-Version", "2022-11-28")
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

    // Get repository file with OAuth or GitHub App token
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

    // Get repositories belonging to authenticated GitHub user (OAuth)
    public List<MyRepositoryResponse> getMyRepositories(
            String accessToken) {

        List<MyRepositoryResponse> repositories = restClient.get()
                .uri("/user/repos?sort=updated&per_page=100")
                .header("Authorization", "Bearer " + accessToken)
                .retrieve()
                .body(new ParameterizedTypeReference<
                        List<MyRepositoryResponse>>() {});

        return repositories != null
                ? repositories
                : new ArrayList<>();
    }

    // Get all repositories accessible to GitHub App installation
    public List<MyRepositoryResponse> getInstallationRepositories()
            throws Exception {

        String installationToken =
                gitHubAppService.generateInstallationAccessToken();

        List<MyRepositoryResponse> allRepositories = new ArrayList<>();

        int page = 1;
        boolean hasMore = true;

        while (hasMore) {

            final int currentPage = page;

            InstallationRepositoriesResponse response =
                    restClient.get()
                            .uri(uriBuilder -> uriBuilder
                                    .path("/installation/repositories")
                                    .queryParam("per_page", 100)
                                    .queryParam("page", currentPage)
                                    .build())
                            .header("Authorization",
                                    "Bearer " + installationToken)
                            .retrieve()
                            .body(InstallationRepositoriesResponse.class);

            List<MyRepositoryResponse> pageRepositories =
                    response != null
                            ? response.getRepositories()
                            : null;

            if (pageRepositories == null || pageRepositories.isEmpty()) {
                hasMore = false;
            } else {
                allRepositories.addAll(pageRepositories);
                page++;
            }
        }

        return allRepositories;
    }

    // Get a file using GitHub App installation token
    public String getRepositoryFileUsingApp(
            String owner,
            String repo,
            String path) throws Exception {

        String installationToken =
                gitHubAppService.generateInstallationAccessToken();

        return getRepositoryFile(owner, repo, path, installationToken);
    }

    // Discover dependency files using GitHub App installation token
    public List<DependencyFileResponse> discoverDependencyFilesUsingApp(
            String owner,
            String repo,
            String branch) throws Exception {

        String installationToken =
                gitHubAppService.generateInstallationAccessToken();

        return discoverDependencyFiles(
                owner, repo, branch, installationToken);
    }

    // Discover dependency files in repository root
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
                // Dependency file does not exist in repository root.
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

    // GitHub installation repositories API response
    public static class InstallationRepositoriesResponse {

        private List<MyRepositoryResponse> repositories;

        public List<MyRepositoryResponse> getRepositories() {
            return repositories;
        }

        public void setRepositories(
                List<MyRepositoryResponse> repositories) {
            this.repositories = repositories;
        }
    }
}
