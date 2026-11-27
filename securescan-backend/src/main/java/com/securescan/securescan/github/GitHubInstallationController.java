
package com.securescan.securescan.github;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/github-app")
public class GitHubInstallationController {

    private final GitHubService gitHubService;

    public GitHubInstallationController(GitHubService gitHubService) {
        this.gitHubService = gitHubService;
    }

    @GetMapping("/repositories")
    public ResponseEntity<?> getInstallationRepositories() {

        try {
            List<MyRepositoryResponse> repositories =
                    gitHubService.getInstallationRepositories();

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "totalRepositories", repositories.size(),
                    "repositories", repositories
            ));

        } catch (Exception e) {

            return ResponseEntity.internalServerError().body(Map.of(
                    "success", false,
                    "message", "Unable to fetch installation repositories",
                    "error", e.getMessage()
            ));
        }
    }
}
