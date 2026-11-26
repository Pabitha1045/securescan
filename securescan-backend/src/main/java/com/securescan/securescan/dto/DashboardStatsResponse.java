package com.securescan.securescan.dto;

public class DashboardStatsResponse {

    private long totalRepositories;
    private long scansCompleted;
    private long criticalVulnerabilities;
    private long totalVulnerabilityFindings;

    public DashboardStatsResponse(
            long totalRepositories,
            long scansCompleted,
            long criticalVulnerabilities,
            long totalVulnerabilityFindings) {

        this.totalRepositories = totalRepositories;
        this.scansCompleted = scansCompleted;
        this.criticalVulnerabilities = criticalVulnerabilities;
        this.totalVulnerabilityFindings = totalVulnerabilityFindings;
    }

    public long getTotalRepositories() {
        return totalRepositories;
    }

    public long getScansCompleted() {
        return scansCompleted;
    }

    public long getCriticalVulnerabilities() {
        return criticalVulnerabilities;
    }

    public long getTotalVulnerabilityFindings() {
        return totalVulnerabilityFindings;
    }
}