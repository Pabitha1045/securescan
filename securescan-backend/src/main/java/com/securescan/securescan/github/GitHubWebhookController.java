
package com.securescan.securescan.github;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.securescan.securescan.entity.GitHubRepository;
import com.securescan.securescan.repository.GitHubRepositoryRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

@RestController
@RequestMapping("/api/webhooks")
public class GitHubWebhookController {

    private final ObjectMapper objectMapper;
    private final GitHubRepositoryRepository repositoryRepository;
    private final String webhookSecret;

    public GitHubWebhookController(
            ObjectMapper objectMapper,
            GitHubRepositoryRepository repositoryRepository,
            @Value("${securescan.github.webhook-secret}")
            String webhookSecret) {

        this.objectMapper = objectMapper;
        this.repositoryRepository = repositoryRepository;
        this.webhookSecret = webhookSecret;
    }

    @PostMapping("/github")
    public ResponseEntity<String> receiveWebhook(
            @RequestHeader(value = "X-Hub-Signature-256",
                    required = false) String signature,
            @RequestHeader(value = "X-GitHub-Event",
                    required = false) String event,
            @RequestBody String payload) {

        try {
            if (!isValidSignature(payload, signature)) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body("Invalid webhook signature");
            }

            if (!"push".equals(event)) {
                return ResponseEntity.ok("Event ignored: " + event);
            }

            JsonNode root = objectMapper.readTree(payload);

            JsonNode repositoryNode = root.path("repository");

            long githubRepoId =
                    repositoryNode.path("id").asLong();

            String fullName =
                    repositoryNode.path("full_name").asText();

            String branch =
                    root.path("ref").asText();

            if (githubRepoId <= 0 || fullName.isBlank()) {
                return ResponseEntity.badRequest()
                        .body("Invalid repository information");
            }

            System.out.println("--------------------------------");
            System.out.println("GitHub PUSH received");
            System.out.println("Repository: " + fullName);
            System.out.println("GitHub Repository ID: " + githubRepoId);
            System.out.println("Branch: " + branch);
            System.out.println("--------------------------------");

            GitHubRepository repository =
                    repositoryRepository
                            .findByGithubRepoId(githubRepoId)
                            .orElse(null);

            if (repository == null) {
                System.out.println(
                        "Repository is not registered in SecureScan: "
                                + fullName
                );

                return ResponseEntity.ok(
                        "Webhook received. Repository not registered."
                );
            }

            System.out.println(
                    "SecureScan repository found: "
                            + repository.getFullName()
            );

            // Automatic scanning will be connected in the next step.

            return ResponseEntity.ok(
                    "Push received successfully for " + fullName
            );

        } catch (Exception exception) {

            exception.printStackTrace();

            return ResponseEntity.internalServerError()
                    .body("Webhook processing failed");
        }
    }

    private boolean isValidSignature(
            String payload,
            String signature) {

        try {
            if (signature == null
                    || !signature.startsWith("sha256=")) {
                return false;
            }

            Mac mac = Mac.getInstance("HmacSHA256");

            SecretKeySpec secretKey = new SecretKeySpec(
                    webhookSecret.getBytes(StandardCharsets.UTF_8),
                    "HmacSHA256"
            );

            mac.init(secretKey);

            byte[] hash = mac.doFinal(
                    payload.getBytes(StandardCharsets.UTF_8)
            );

            String expectedSignature =
                    "sha256=" + HexFormat.of().formatHex(hash);

            return MessageDigest.isEqual(
                    expectedSignature.getBytes(StandardCharsets.UTF_8),
                    signature.getBytes(StandardCharsets.UTF_8)
            );

        } catch (Exception exception) {
            return false;
        }
    }
}
