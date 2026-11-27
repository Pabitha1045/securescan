
package com.securescan.securescan.github;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.securescan.securescan.entity.GitHubUser;
import com.securescan.securescan.repository.GitHubUserRepository;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

@Service
public class GitHubEmailService {

    private final GitHubUserRepository userRepository;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;

    public GitHubEmailService(
            GitHubUserRepository userRepository,
            ObjectMapper objectMapper) {
        this.userRepository = userRepository;
        this.objectMapper = objectMapper;
        this.restClient = RestClient.create();
    }

    @Transactional
    public String fetchAndSaveEmail(Long githubId, String accessToken) {

        String response = restClient.get()
                .uri("https://api.github.com/user/emails")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                .header(HttpHeaders.ACCEPT, "application/vnd.github+json")
                .retrieve()
                .body(String.class);

        try {
            JsonNode emails = objectMapper.readTree(response);

            String selectedEmail = null;

            for (JsonNode emailNode : emails) {
                boolean primary = emailNode.path("primary").asBoolean(false);
                boolean verified = emailNode.path("verified").asBoolean(false);

                if (primary && verified) {
                    selectedEmail = emailNode.path("email").asText();
                    break;
                }
            }

            if (selectedEmail == null || selectedEmail.isBlank()) {
                throw new RuntimeException(
                        "No primary verified GitHub email found. " +
                        "Please make an email public or verify an email in GitHub settings.");
            }

            GitHubUser user = userRepository.findByGithubId(githubId)
                    .orElseThrow(() ->
                            new RuntimeException("GitHub user not found"));

            user.setEmail(selectedEmail);
            userRepository.save(user);

            return selectedEmail;

        } catch (Exception exception) {
            throw new RuntimeException(
                    "Unable to retrieve GitHub email: " + exception.getMessage(),
                    exception);
        }
    }
}
