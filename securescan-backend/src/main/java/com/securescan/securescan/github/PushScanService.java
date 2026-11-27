
package com.securescan.securescan.github;

import com.securescan.securescan.entity.GitHubRepository;
import com.securescan.securescan.repository.GitHubRepositoryRepository;
import com.securescan.securescan.scanner.DependencyScanResult;
import com.securescan.securescan.scanner.DependencyScanService;
import com.securescan.securescan.scanner.NpmLockfileParserService;
import com.securescan.securescan.scanner.ParsedDependency;
import com.securescan.securescan.service.ScanHistoryService;
import com.securescan.securescan.service.VulnerabilityEmailService;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PushScanService {

    private final GitHubRepositoryRepository repositoryRepository;
    private final GitHubService gitHubService;
    private final NpmLockfileParserService npmLockfileParserService;
    private final DependencyScanService dependencyScanService;
    private final ScanHistoryService scanHistoryService;
    private final VulnerabilityEmailService vulnerabilityEmailService;

    public PushScanService(
            GitHubRepositoryRepository repositoryRepository,
            GitHubService gitHubService,
            NpmLockfileParserService npmLockfileParserService,
            DependencyScanService dependencyScanService,
            ScanHistoryService scanHistoryService,
            VulnerabilityEmailService vulnerabilityEmailService) {

        this.repositoryRepository = repositoryRepository;
        this.gitHubService = gitHubService;
        this.npmLockfileParserService = npmLockfileParserService;
        this.dependencyScanService = dependencyScanService;
        this.scanHistoryService = scanHistoryService;
        this.vulnerabilityEmailService = vulnerabilityEmailService;
    }

    public void scanAfterPush(Long githubRepoId, String fullName) {

        try {
            // 1. Find repository
            GitHubRepository repository =
                    repositoryRepository.findByGithubRepoId(githubRepoId)
                            .orElse(null);

            if (repository == null) {
                System.out.println("Repository not registered: " + fullName);
                return;
            }

            // 2. Check monitoring status
            if (!repository.isMonitoringEnabled()) {
                System.out.println("Monitoring is disabled: " + fullName);
                return;
            }

            // 3. Get repository owner and name
            String[] parts = fullName.split("/", 2);

            if (parts.length != 2) {
                throw new RuntimeException(
                        "Invalid repository name: " + fullName);
            }

            String owner = parts[0];
            String repo = parts[1];

            System.out.println(
                    "Starting automatic NPM scan: " + fullName);

            // 4. Fetch package-lock.json
            String lockFile =
                    gitHubService.getRepositoryFileUsingApp(
                            owner,
                            repo,
                            "package-lock.json"
                    );

            // 5. Parse dependencies
            List<ParsedDependency> dependencies =
                    npmLockfileParserService.parsePackageLock(lockFile);

            System.out.println(
                    "Dependencies found: " + dependencies.size());

            // 6. Scan dependencies
            List<DependencyScanResult> results =
                    dependencyScanService.scanDependencies(
                            dependencies,
                            "npm"
                    );

            // 7. Save scan history
            scanHistoryService.saveScan(
                    repository.getGithubRepoId(),
                    repository.getFullName(),
                    "NPM",
                    results
            );

            System.out.println(
                    "Automatic scan completed: " + fullName);

            // 8. Get repository owner's email
            String recipient =
                    repository.getGithubUser().getEmail();

            // 9. Send vulnerability report
            if (recipient != null && !recipient.isBlank()) {

                try {
                    vulnerabilityEmailService.sendVulnerabilityReport(
                            recipient,
                            repository.getFullName(),
                            results
                    );

                    System.out.println(
                            "Vulnerability report email sent to repository owner.");

                } catch (Exception emailException) {
                    System.err.println(
                            "Scan completed, but report email could not be sent.");

                    emailException.printStackTrace();
                }

            } else {
                System.err.println(
                        "No GitHub email saved for repository owner.");
            }

        } catch (Exception exception) {

            System.err.println(
                    "Automatic scan failed for " + fullName);

            exception.printStackTrace();
        }
    }
}
