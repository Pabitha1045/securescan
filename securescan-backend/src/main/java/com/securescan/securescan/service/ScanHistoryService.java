
package com.securescan.securescan.service;

import com.securescan.securescan.entity.ScanHistory;
import com.securescan.securescan.entity.VulnerabilityFinding;
import com.securescan.securescan.repository.ScanHistoryRepository;
import com.securescan.securescan.repository.VulnerabilityFindingRepository;
import com.securescan.securescan.scanner.DependencyScanResult;
import com.securescan.securescan.scanner.OsvResponse;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class ScanHistoryService {

    private final ScanHistoryRepository scanHistoryRepository;
    private final VulnerabilityFindingRepository findingRepository;

    public ScanHistoryService(
            ScanHistoryRepository scanHistoryRepository,
            VulnerabilityFindingRepository findingRepository) {

        this.scanHistoryRepository = scanHistoryRepository;
        this.findingRepository = findingRepository;
    }

    @Transactional
    public ScanHistory saveScan(
            Long githubRepoId,
            String repositoryName,
            String scanType,
            List<DependencyScanResult> results) {

        LocalDateTime startedAt = LocalDateTime.now();

        int totalDependencies = results.size();
        int vulnerableDependencies = 0;
        int totalVulnerabilities = 0;

        boolean scanFailed = false;

        // Calculate scan statistics
        for (DependencyScanResult result : results) {

            int count = result.getVulnerabilityCount();

            if (count < 0) {
                scanFailed = true;
                continue;
            }

            if (count > 0) {
                vulnerableDependencies++;
                totalVulnerabilities += count;
            }
        }

        // Create scan history
        ScanHistory history = new ScanHistory();

        history.setGithubRepoId(githubRepoId);
        history.setRepositoryName(repositoryName);
        history.setScanType(scanType);
        history.setStatus(scanFailed ? "PARTIAL" : "COMPLETED");

        history.setTotalDependencies(totalDependencies);
        history.setVulnerableDependencies(vulnerableDependencies);
        history.setTotalVulnerabilities(totalVulnerabilities);

        history.setStartedAt(startedAt);
        history.setCompletedAt(LocalDateTime.now());

        // Save parent scan first
        ScanHistory savedHistory =
                scanHistoryRepository.save(history);

        // Prepare individual vulnerability findings
        List<VulnerabilityFinding> findings = new ArrayList<>();

        for (DependencyScanResult result : results) {

            if (result.getVulnerabilities() == null) {
                continue;
            }

            for (OsvResponse.Vulnerability vulnerability
                    : result.getVulnerabilities()) {

                VulnerabilityFinding finding =
                        new VulnerabilityFinding();

                finding.setScanHistory(savedHistory);
                finding.setPackageName(result.getPackageName());
                finding.setInstalledVersion(result.getVersion());

                finding.setVulnerabilityId(vulnerability.getId());
                finding.setSummary(vulnerability.getSummary());
                finding.setDetails(vulnerability.getDetails());

                finding.setSeverity(extractSeverity(vulnerability));
                finding.setFixedVersion(
                        extractFixedVersion(vulnerability)
                );

                findings.add(finding);
            }
        }

        // Save all vulnerability findings
        if (!findings.isEmpty()) {
            findingRepository.saveAll(findings);
        }

        System.out.println("--------------------------------");
        System.out.println("Scan history saved successfully.");
        System.out.println("Scan ID: " + savedHistory.getId());
        System.out.println("Dependencies: " + totalDependencies);
        System.out.println("Vulnerable dependencies: " + vulnerableDependencies);
        System.out.println("Vulnerability findings: " + findings.size());
        System.out.println("--------------------------------");

        return savedHistory;
    }

    private String extractSeverity(
            OsvResponse.Vulnerability vulnerability) {

        if (vulnerability.getSeverity() == null
                || vulnerability.getSeverity().isEmpty()) {
            return "UNKNOWN";
        }

        String score = vulnerability.getSeverity().get(0).getScore();

        if (score == null || score.isBlank()) {
            return "UNKNOWN";
        }

        try {
            // CVSS vector strings can also be supplied by OSV.
            if (score.startsWith("CVSS:")) {
                return "CVSS: " + score;
            }

            double value = Double.parseDouble(score);

            if (value >= 9.0) return "CRITICAL";
            if (value >= 7.0) return "HIGH";
            if (value >= 4.0) return "MEDIUM";
            if (value > 0.0) return "LOW";

            return "NONE";

        } catch (NumberFormatException exception) {
            return "UNKNOWN";
        }
    }

    private String extractFixedVersion(
            OsvResponse.Vulnerability vulnerability) {

        if (vulnerability.getAffected() == null) {
            return null;
        }

        for (OsvResponse.Affected affected : vulnerability.getAffected()) {

            if (affected.getRanges() == null) {
                continue;
            }

            for (OsvResponse.Range range : affected.getRanges()) {

                if (range.getEvents() == null) {
                    continue;
                }

                for (OsvResponse.Event event : range.getEvents()) {

                    if (event.getFixed() != null
                            && !event.getFixed().isBlank()) {
                        return event.getFixed();
                    }
                }
            }
        }

        return null;
    }

    public List<ScanHistory> getRepositoryHistory(Long githubRepoId) {

        return scanHistoryRepository
                .findByGithubRepoIdOrderByStartedAtDesc(githubRepoId);
    }

    public List<ScanHistory> getAllScanHistory() {

        return scanHistoryRepository.findAllByOrderByStartedAtDesc();
    }

    public List<VulnerabilityFinding> getFindings(Long scanHistoryId) {

        return findingRepository.findByScanHistoryId(scanHistoryId);
    }
}
