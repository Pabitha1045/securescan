
package com.securescan.securescan.github;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWK;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.interfaces.RSAPrivateKey;
import java.time.Instant;
import java.util.Date;
import java.util.Map;

@Service
public class GitHubAppService {

    @Value("${github.app.id}")
    private String appId;

    @Value("${github.app.installation-id}")
    private String installationId;

    @Value("${github.app.private-key-path}")
    private String privateKeyPath;

    private final RestClient restClient;

    public GitHubAppService(RestClient.Builder builder) {

        this.restClient = builder
                .baseUrl("https://api.github.com")
                .defaultHeader("Accept", "application/vnd.github+json")
                .defaultHeader("X-GitHub-Api-Version", "2022-11-28")
                .defaultHeader("User-Agent", "SecureScan")
                .build();
    }

    public String generateJwt() throws Exception {

        Path keyPath = Path.of(privateKeyPath);

        if (!keyPath.isAbsolute()) {
            keyPath = Path.of(System.getProperty("user.dir"))
                    .resolve(keyPath)
                    .normalize();
        }

        String pem = Files.readString(keyPath);

        RSAKey rsaKey = (RSAKey) JWK.parseFromPEMEncodedObjects(pem);

        RSAPrivateKey privateKey = rsaKey.toRSAPrivateKey();

        Instant now = Instant.now();

        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .issuer(appId)
                .issueTime(Date.from(now.minusSeconds(60)))
                .expirationTime(Date.from(now.plusSeconds(540)))
                .build();

        SignedJWT signedJWT = new SignedJWT(
                new JWSHeader.Builder(JWSAlgorithm.RS256).build(),
                claims
        );

        signedJWT.sign(new RSASSASigner(privateKey));

        return signedJWT.serialize();
    }

    public String generateInstallationAccessToken() throws Exception {

        String jwt = generateJwt();

        Map<?, ?> response = restClient.post()
                .uri("/app/installations/{id}/access_tokens", installationId)
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + jwt)
                .body(Map.of())
                .retrieve()
                .body(Map.class);

        if (response == null || response.get("token") == null) {
            throw new IllegalStateException(
                    "GitHub did not return an installation access token"
            );
        }

        return response.get("token").toString();
    }
}
