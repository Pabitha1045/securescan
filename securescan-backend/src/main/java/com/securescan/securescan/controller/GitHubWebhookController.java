
package com.securescan.securescan.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;

import com.fasterxml.jackson.databind.ObjectMapper;

@RestController
@RequestMapping("/api/webhooks/github")
public class GitHubWebhookController {

    @Value("${securescan.github.webhook-secret}")
    private String webhookSecret;

    private final ObjectMapper objectMapper;

    public GitHubWebhookController(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @PostMapping
    public ResponseEntity<?> receiveWebhook(
            @RequestHeader(
                value = "X-Hub-Signature-256",
                required = false
            ) String signature,
            @RequestHeader(
                value = "X-GitHub-Event",
                required = false
            ) String event,
            @RequestBody byte[] payload) {

        try {
            if (signature == null || !isValidSignature(payload, signature)) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("message", "Invalid webhook signature"));
            }

            if (!"push".equals(event)) {
                return ResponseEntity.ok(
                        Map.of("message", "Event ignored", "event", String.valueOf(event))
                );
            }

            Map<?, ?> data = objectMapper.readValue(payload, Map.class);

            Map<?, ?> repository = (Map<?, ?>) data.get("repository");

            String fullName = String.valueOf(repository.get("full_name"));
            String branch = String.valueOf(data.get("ref"));

            System.out.println("GitHub Push Received!");
            System.out.println("Repository: " + fullName);
            System.out.println("Branch: " + branch);

            return ResponseEntity.ok(
                    Map.of(
                        "message", "GitHub push received successfully",
                        "repository", fullName,
                        "branch", branch
                    )
            );

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message", "Webhook processing failed"));
        }
    }

    private boolean isValidSignature(byte[] payload, String signature) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");

            SecretKeySpec key = new SecretKeySpec(
                    webhookSecret.getBytes(StandardCharsets.UTF_8),
                    "HmacSHA256"
            );

            mac.init(key);

            byte[] hash = mac.doFinal(payload);

            String expected = "sha256=" + HexFormat.of().formatHex(hash);

            return MessageDigest.isEqual(
                    expected.getBytes(StandardCharsets.UTF_8),
                    signature.getBytes(StandardCharsets.UTF_8)
            );

        } catch (Exception e) {
            return false;
        }
    }
}
