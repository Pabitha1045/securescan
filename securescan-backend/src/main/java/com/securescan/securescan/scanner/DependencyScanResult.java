
package com.securescan.securescan.scanner;

import java.util.List;

public class DependencyScanResult {

    private String packageName;
    private String version;
    private boolean exactVersion;
    private int vulnerabilityCount;
    private List<OsvResponse.Vulnerability> vulnerabilities;

    public DependencyScanResult(
            String packageName,
            String version,
            boolean exactVersion,
            int vulnerabilityCount,
            List<OsvResponse.Vulnerability> vulnerabilities) {

        this.packageName = packageName;
        this.version = version;
        this.exactVersion = exactVersion;
        this.vulnerabilityCount = vulnerabilityCount;
        this.vulnerabilities = vulnerabilities;
    }

    public String getPackageName() {
        return packageName;
    }

    public String getVersion() {
        return version;
    }

    public boolean isExactVersion() {
        return exactVersion;
    }

    public int getVulnerabilityCount() {
        return vulnerabilityCount;
    }

    public List<OsvResponse.Vulnerability> getVulnerabilities() {
        return vulnerabilities;
    }
}
