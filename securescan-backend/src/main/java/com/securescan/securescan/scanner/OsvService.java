
package com.securescan.securescan.scanner;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class OsvService {

    private final RestClient restClient;

    public OsvService(RestClient.Builder builder) {
        this.restClient = builder
                .baseUrl("https://api.osv.dev")
                .defaultHeader("Content-Type", "application/json")
                .build();
    }

    // Query package-level vulnerabilities
    public OsvResponse checkPackage(
            String packageName,
            String ecosystem) {

        OsvRequest request = new OsvRequest();
        request.setPackageInfo(
                new OsvRequest.PackageInfo(packageName, ecosystem)
        );

        return restClient.post()
                .uri("/v1/query")
                .body(request)
                .retrieve()
                .body(OsvResponse.class);
    }

    // Query vulnerabilities for a specific version
    public OsvResponse checkPackageVersion(
            String packageName,
            String ecosystem,
            String version) {

        OsvRequest request = new OsvRequest(
                packageName,
                ecosystem,
                version
        );

        return restClient.post()
                .uri("/v1/query")
                .body(request)
                .retrieve()
                .body(OsvResponse.class);
    }
}
