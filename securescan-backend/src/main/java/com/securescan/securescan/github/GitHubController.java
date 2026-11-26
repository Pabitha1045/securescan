
package com.securescan.securescan.github;

import java.util.List;
import java.util.Map;

import com.securescan.securescan.entity.GitHubRepository;
import com.securescan.securescan.service.GitHubRepositoryService;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.user.OAuth2User;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/github")
public class GitHubController {

    private final GitHubService gitHubService;
    private final GitHubRepositoryService repositoryService;
    private final OAuth2AuthorizedClientService authorizedClientService;

    public GitHubController(
            GitHubService gitHubService,
            GitHubRepositoryService repositoryService,
            OAuth2AuthorizedClientService authorizedClientService) {

        this.gitHubService = gitHubService;
        this.repositoryService = repositoryService;
        this.authorizedClientService = authorizedClientService;
    }

    // Get repository details from GitHub
    @GetMapping("/{owner}/{repo}")
    public GitHubRepositoryResponse getRepository(
            @PathVariable String owner,
            @PathVariable String repo) {

        return gitHubService.getRepository(owner, repo);
    }

    // Get a file from a GitHub repository
    @GetMapping("/{owner}/{repo}/file")
    public String getRepositoryFile(
            @PathVariable String owner,
            @PathVariable String repo,
            @RequestParam String path) {

        return gitHubService.getRepositoryFile(owner, repo, path);
    }

    // Get repositories from GitHub
    @GetMapping("/my-repositories")
    public List<MyRepositoryResponse> getMyRepositories(
            @AuthenticationPrincipal OAuth2User principal,
            OAuth2AuthenticationToken authentication) {

        if (principal == null) {
            throw new RuntimeException(
                    "Please connect your GitHub account first");
        }

        OAuth2AuthorizedClient authorizedClient =
                authorizedClientService.loadAuthorizedClient(
                        authentication.getAuthorizedClientRegistrationId(),
                        authentication.getName());

        if (authorizedClient == null) {
            throw new RuntimeException(
                    "GitHub authorization not found");
        }

        OAuth2AccessToken accessToken =
                authorizedClient.getAccessToken();

        return gitHubService.getMyRepositories(
                accessToken.getTokenValue());
    }

    // Save GitHub repositories into MySQL
    @PostMapping("/sync-repositories")
    public List<GitHubRepository> syncRepositories(
            @AuthenticationPrincipal OAuth2User principal,
            OAuth2AuthenticationToken authentication) {

        if (principal == null) {
            throw new RuntimeException(
                    "Please connect your GitHub account first");
        }

        Long githubId = ((Number) principal.getAttribute("id"))
                .longValue();

        OAuth2AuthorizedClient authorizedClient =
                authorizedClientService.loadAuthorizedClient(
                        authentication.getAuthorizedClientRegistrationId(),
                        authentication.getName());

        if (authorizedClient == null) {
            throw new RuntimeException(
                    "GitHub authorization not found");
        }

        List<MyRepositoryResponse> repositories =
                gitHubService.getMyRepositories(
                        authorizedClient.getAccessToken().getTokenValue());

        return repositoryService.saveRepositories(
                githubId, repositories);
    }

    // Get repositories saved in MySQL
    @GetMapping("/saved-repositories")
    public List<GitHubRepository> getSavedRepositories(
            @AuthenticationPrincipal OAuth2User principal) {

        if (principal == null) {
            throw new RuntimeException(
                    "Please connect your GitHub account first");
        }

        Long githubId = ((Number) principal.getAttribute("id"))
                .longValue();

        return repositoryService.getRepositories(githubId);
    }

    // Get logged-in GitHub user
    @GetMapping("/me")
    public Map<String, Object> getLoggedInUser(
            @AuthenticationPrincipal OAuth2User principal) {

        if (principal == null) {
            return Map.of("authenticated", false);
        }

        return Map.of(
                "authenticated", true,
                "username", principal.getAttribute("login")
        );
    }
}
