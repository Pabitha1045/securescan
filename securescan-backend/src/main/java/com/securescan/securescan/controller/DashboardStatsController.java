
package com.securescan.securescan.controller;

import java.util.List;
import java.util.Map;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.securescan.securescan.entity.GitHubRepository;
import com.securescan.securescan.repository.ScanHistoryRepository;
import com.securescan.securescan.repository.VulnerabilityFindingRepository;
import com.securescan.securescan.service.GitHubRepositoryService;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardStatsController {

    private final GitHubRepositoryService repositoryService;
    private final ScanHistoryRepository scanHistoryRepository;
    private final VulnerabilityFindingRepository findingRepository;

    public DashboardStatsController(
            GitHubRepositoryService repositoryService,
            ScanHistoryRepository scanHistoryRepository,
            VulnerabilityFindingRepository findingRepository) {

        this.repositoryService = repositoryService;
        this.scanHistoryRepository = scanHistoryRepository;
        this.findingRepository = findingRepository;
    }

    @GetMapping("/stats")
    public Map<String, Long> getDashboardStats(
            @AuthenticationPrincipal OAuth2User principal) {

        if (principal == null) {
            throw new IllegalStateException(
                    "Please connect your GitHub account"
            );
        }

        Number githubIdValue = principal.getAttribute("id");

        if (githubIdValue == null) {
            throw new IllegalStateException(
                    "GitHub user ID not found"
            );
        }

        Long githubId = githubIdValue.longValue();

        // Get repositories belonging to the logged-in user
        List<GitHubRepository> repositories =
                repositoryService.getRepositories(githubId);

        List<Long> repoIds = repositories.stream()
                .map(GitHubRepository::getGithubRepoId)
                .toList();

        long totalRepositories = repositories.size();

        // Return zero when there are no repositories
        if (repoIds.isEmpty()) {
            return Map.of(
                    "totalRepositories", 0L,
                    "scansCompleted", 0L,
                    "criticalVulnerabilities", 0L,
                    "totalVulnerabilityFindings", 0L
            );
        }

        // Count completed scans
        long scansCompleted =
                scanHistoryRepository
                        .countByGithubRepoIdInAndStatusIgnoreCase(
                                repoIds,
                                "COMPLETED"
                        );

        // Count all vulnerability findings
        long totalFindings =
                findingRepository
                        .countByScanHistory_GithubRepoIdIn(repoIds);

        // Count critical vulnerabilities
        long criticalFindings =
                findingRepository
                        .countByScanHistory_GithubRepoIdInAndSeverityIgnoreCase(
                                repoIds,
                                "CRITICAL"
                        );

        return Map.of(
                "totalRepositories", totalRepositories,
                "scansCompleted", scansCompleted,
                "criticalVulnerabilities", criticalFindings,
                "totalVulnerabilityFindings", totalFindings
        );
    }
}
