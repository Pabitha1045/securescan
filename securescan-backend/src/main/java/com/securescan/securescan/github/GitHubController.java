package com.securescan.securescan.github;

import java.util.List;
import java.util.Map;

import com.securescan.securescan.entity.GitHubRepository;
import com.securescan.securescan.entity.ScanHistory;

import com.securescan.securescan.scanner.DependencyFileResponse;
import com.securescan.securescan.scanner.DependencyParserService;
import com.securescan.securescan.scanner.ParsedDependency;
import com.securescan.securescan.scanner.DependencyScanService;
import com.securescan.securescan.scanner.DependencyScanResult;
import com.securescan.securescan.scanner.NpmLockfileParserService;

import com.securescan.securescan.service.GitHubRepositoryService;
import com.securescan.securescan.service.ScanHistoryService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/github")
public class GitHubController {

    private final GitHubService gitHubService;
    private final GitHubRepositoryService repositoryService;
    private final OAuth2AuthorizedClientService authorizedClientService;
    private final DependencyParserService dependencyParserService;
    private final DependencyScanService dependencyScanService;
    private final NpmLockfileParserService npmLockfileParserService;
    private final ScanHistoryService scanHistoryService;
    private final GitHubEmailService gitHubEmailService;
    private final PushScanService pushScanService;

    public GitHubController(
            GitHubService gitHubService,
            GitHubRepositoryService repositoryService,
            OAuth2AuthorizedClientService authorizedClientService,
            DependencyParserService dependencyParserService,
            DependencyScanService dependencyScanService,
            NpmLockfileParserService npmLockfileParserService,
            ScanHistoryService scanHistoryService,
            GitHubEmailService gitHubEmailService,
            PushScanService pushScanService) {

        this.gitHubService = gitHubService;
        this.repositoryService = repositoryService;
        this.authorizedClientService = authorizedClientService;
        this.dependencyParserService = dependencyParserService;
        this.dependencyScanService = dependencyScanService;
        this.npmLockfileParserService = npmLockfileParserService;
        this.scanHistoryService = scanHistoryService;
        this.gitHubEmailService = gitHubEmailService;
        this.pushScanService = pushScanService;
    }

    // 1. Get repository details
    @GetMapping("/{owner}/{repo}")
    public GitHubRepositoryResponse getRepository(
            @PathVariable String owner,
            @PathVariable String repo) {

        return gitHubService.getRepository(owner, repo);
    }

    // 2. Get repository file
    @GetMapping("/{owner}/{repo}/file")
    public String getRepositoryFile(
            @PathVariable String owner,
            @PathVariable String repo,
            @RequestParam String path,
            OAuth2AuthenticationToken authentication) {

        String accessToken = getAccessToken(authentication);

        return gitHubService.getRepositoryFile(
                owner, repo, path, accessToken);
    }

    // 3. Get authenticated user's repositories
    @GetMapping("/my-repositories")
    public List<MyRepositoryResponse> getMyRepositories(
            OAuth2AuthenticationToken authentication) {

        String accessToken = getAccessToken(authentication);

        return gitHubService.getMyRepositories(accessToken);
    }

    // 4. Synchronize repositories with MySQL
    @PostMapping("/sync-repositories")
    public Map<String, String> syncRepositories(
            OAuth2AuthenticationToken authentication,
            @AuthenticationPrincipal OAuth2User principal) {

        String accessToken = getAccessToken(authentication);

        Number githubIdValue = principal.getAttribute("id");
        Long githubId = githubIdValue.longValue();

        List<MyRepositoryResponse> repositories =
                gitHubService.getMyRepositories(accessToken);

        repositoryService.saveRepositories(githubId, repositories);

        return Map.of(
                "message", "Repositories synchronized successfully",
                "count", String.valueOf(repositories.size())
        );
    }

    // 5. Get repositories saved in MySQL
    @GetMapping("/saved-repositories")
    public List<GitHubRepository> getSavedRepositories(
            @AuthenticationPrincipal OAuth2User principal) {

        Number githubIdValue = principal.getAttribute("id");
        Long githubId = githubIdValue.longValue();

        return repositoryService.getRepositories(githubId);
    }

    // 6. Get authenticated GitHub user
    @GetMapping("/me")
    public Map<String, Object> getCurrentUser(
            @AuthenticationPrincipal OAuth2User principal) {

        if (principal == null) {
            return Map.of("authenticated", false);
        }

        return Map.of(
                "authenticated", true,
                "username", principal.getAttribute("login")
        );
    }

    // 7. Discover dependency files
    @GetMapping("/{owner}/{repo}/dependency-files")
    public List<DependencyFileResponse> discoverDependencyFiles(
            @PathVariable String owner,
            @PathVariable String repo,
            @RequestParam(defaultValue = "main") String branch,
            OAuth2AuthenticationToken authentication) {

        String accessToken = getAccessToken(authentication);

        return gitHubService.discoverDependencyFiles(
                owner, repo, branch, accessToken);
    }

    // 8. Parse Python requirements
    @GetMapping("/{owner}/{repo}/parse-dependencies")
    public List<ParsedDependency> parseDependencies(
            @PathVariable String owner,
            @PathVariable String repo,
            @RequestParam String path,
            OAuth2AuthenticationToken authentication) {

        String accessToken = getAccessToken(authentication);

        String fileContent = gitHubService.getRepositoryFile(
                owner, repo, path, accessToken);

        return dependencyParserService.parseRequirementsTxt(fileContent);
    }

    // 9. Scan Python dependencies
    @GetMapping("/{owner}/{repo}/scan")
    public List<DependencyScanResult> scanRepository(
            @PathVariable String owner,
            @PathVariable String repo,
            @RequestParam String path,
            OAuth2AuthenticationToken authentication) {

        String accessToken = getAccessToken(authentication);

        String fileContent = gitHubService.getRepositoryFile(
                owner, repo, path, accessToken);

        List<ParsedDependency> dependencies =
                dependencyParserService.parseRequirementsTxt(fileContent);

        return dependencyScanService.scanDependencies(dependencies);
    }

    // 10. Parse NPM lockfile
    @GetMapping("/{owner}/{repo}/parse-npm-lockfile")
    public List<ParsedDependency> parseNpmLockfile(
            @PathVariable String owner,
            @PathVariable String repo,
            @RequestParam String path,
            OAuth2AuthenticationToken authentication) {

        String accessToken = getAccessToken(authentication);

        String fileContent = gitHubService.getRepositoryFile(
                owner, repo, path, accessToken);

        return npmLockfileParserService.parsePackageLock(fileContent);
    }

    // 11. Scan NPM dependencies and save history
    @GetMapping("/{owner}/{repo}/scan-npm")
    public List<DependencyScanResult> scanNpmDependencies(
            @PathVariable String owner,
            @PathVariable String repo,
            @RequestParam String path,
            @RequestParam Long githubRepoId,
            OAuth2AuthenticationToken authentication) {

        String accessToken = getAccessToken(authentication);

        String fileContent = gitHubService.getRepositoryFile(
                owner, repo, path, accessToken);

        List<ParsedDependency> dependencies =
                npmLockfileParserService.parsePackageLock(fileContent);

        List<DependencyScanResult> results =
                dependencyScanService.scanDependencies(
                        dependencies, "npm");

        scanHistoryService.saveScan(
                githubRepoId,
                owner + "/" + repo,
                "NPM",
                results
        );

        return results;
    }

    // 12. Get scan history.
    // This reads history from our database, so a GitHub API access token is not needed.
    @GetMapping("/{owner}/{repo}/scan-history")
    public ResponseEntity<?> getRepositoryScanHistory(
            @PathVariable String owner,
            @PathVariable String repo,
            @RequestParam Long githubRepoId,
            @AuthenticationPrincipal OAuth2User principal) {

        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Please log in with GitHub first."));
        }

        Number githubIdValue = principal.getAttribute("id");
        if (githubIdValue == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "GitHub account ID was not found."));
        }

        Long githubId = githubIdValue.longValue();

        // Confirm that this repository belongs to the logged-in GitHub user.
        GitHubRepository repository = repositoryService
                .getRepositories(githubId)
                .stream()
                .filter(r -> r.getGithubRepoId().equals(githubRepoId))
                .filter(r -> r.getFullName() != null
                        && r.getFullName().equalsIgnoreCase(owner + "/" + repo))
                .findFirst()
                .orElse(null);

        if (repository == null) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("message",
                            "You are not authorized to view this repository's scan history."));
        }

        List<ScanHistory> history =
                scanHistoryService.getRepositoryHistory(githubRepoId);

        return ResponseEntity.ok(history);
    }

    // 13. Enable monitoring, retrieve email and run initial scan
    @PostMapping("/{owner}/{repo}/enable-monitoring")
    public Map<String, Object> enableRepositoryMonitoring(
            @PathVariable String owner,
            @PathVariable String repo,
            OAuth2AuthenticationToken authentication,
            @AuthenticationPrincipal OAuth2User principal) {

        if (principal == null) {
            throw new RuntimeException(
                    "Please connect your GitHub account first");
        }

        Number githubIdValue = principal.getAttribute("id");
        Long githubId = githubIdValue.longValue();

        // Get GitHub access token
        String accessToken = getAccessToken(authentication);

        // Retrieve and save the verified GitHub email
        String email = gitHubEmailService.fetchAndSaveEmail(
                githubId, accessToken);

        String fullName = owner + "/" + repo;

        // Verify repository ownership
        GitHubRepository repository = repositoryService
                .getRepositories(githubId)
                .stream()
                .filter(r -> r.getFullName() != null
                        && r.getFullName().equalsIgnoreCase(fullName))
                .findFirst()
                .orElseThrow(() ->
                        new RuntimeException(
                                "Repository not found or not authorized"));

        // Enable monitoring
        GitHubRepository monitoredRepository =
                repositoryService.enableMonitoring(
                        repository.getGithubRepoId(),
                        githubId);

        // Run initial scan and send vulnerability report
        pushScanService.scanAfterPush(
                monitoredRepository.getGithubRepoId(),
                monitoredRepository.getFullName()
        );

        return Map.of(
                "message",
                "Monitoring enabled and initial scan triggered",
                "repository",
                monitoredRepository.getFullName(),
                "monitoringEnabled",
                monitoredRepository.isMonitoringEnabled(),
                "email",
                email
        );
    }

    // 14. Retrieve GitHub access token for endpoints that call GitHub APIs.
    private String getAccessToken(
            OAuth2AuthenticationToken authentication) {

        if (authentication == null) {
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

        return authorizedClient.getAccessToken().getTokenValue();
    }
}
