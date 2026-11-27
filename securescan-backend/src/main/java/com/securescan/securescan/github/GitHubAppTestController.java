
package com.securescan.securescan.github;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/github-app")
public class GitHubAppTestController {

    private final GitHubAppService gitHubAppService;

    public GitHubAppTestController(GitHubAppService gitHubAppService) {
        this.gitHubAppService = gitHubAppService;
    }

    @GetMapping("/test")
    public ResponseEntity<?> testAuthentication() {

        try {
            String token =
                    gitHubAppService.generateInstallationAccessToken();

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "GitHub App authentication successful!",
                    "tokenReceived", !token.isBlank()
            ));

        } catch (Exception e) {

            return ResponseEntity.internalServerError().body(Map.of(
                    "success", false,
                    "message", "GitHub App authentication failed",
                    "error", e.getMessage()
            ));
        }
    }
}
