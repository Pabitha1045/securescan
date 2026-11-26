
package com.securescan.securescan.scanner;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

@Service
public class DependencyScanService {

    private final OsvService osvService;

    public DependencyScanService(OsvService osvService) {
        this.osvService = osvService;
    }

    public List<DependencyScanResult> scanDependencies(
            List<ParsedDependency> dependencies) {

        return scanDependencies(dependencies, "PyPI");
    }

    public List<DependencyScanResult> scanDependencies(
            List<ParsedDependency> dependencies,
            String ecosystem) {

        List<DependencyScanResult> results = new ArrayList<>();

        for (ParsedDependency dependency : dependencies) {

            System.out.println("--------------------------------");
            System.out.println(
                    "Scanning package: " + dependency.getPackageName()
            );
            System.out.println("Ecosystem: " + ecosystem);

            try {

                OsvResponse response;

                if (!dependency.isExactVersion()
                        || dependency.getVersion() == null
                        || dependency.getVersion().isBlank()) {

                    System.out.println(
                            "Skipping: exact version is required for OSV scanning."
                    );

                    results.add(
                            new DependencyScanResult(
                                    dependency.getPackageName(),
                                    dependency.getVersion(),
                                    false,
                                    -1,
                                    null
                            )
                    );

                    continue;
                }

                System.out.println(
                        "Checking exact version: " + dependency.getVersion()
                );

                response = osvService.checkPackageVersion(
                        dependency.getPackageName(),
                        ecosystem,
                        dependency.getVersion()
                );

                int vulnerabilityCount = 0;

                if (response != null && response.getVulns() != null) {
                    vulnerabilityCount = response.getVulns().size();
                }

                System.out.println(
                        "OSV vulnerabilities found: " + vulnerabilityCount
                );

                results.add(
                        new DependencyScanResult(
                                dependency.getPackageName(),
                                dependency.getVersion(),
                                true,
                                vulnerabilityCount,
                                response == null ? null : response.getVulns()
                        )
                );

            } catch (Exception exception) {

                System.err.println(
                        "OSV ERROR for package: "
                                + dependency.getPackageName()
                );

                System.err.println(
                        "Error message: " + exception.getMessage()
                );

                results.add(
                        new DependencyScanResult(
                                dependency.getPackageName(),
                                dependency.getVersion(),
                                dependency.isExactVersion(),
                                -1,
                                null
                        )
                );
            }
        }

        System.out.println("--------------------------------");
        System.out.println("Dependency scanning completed.");

        return results;
    }
}
