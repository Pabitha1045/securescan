
package com.securescan.securescan.controller;

import com.securescan.securescan.dto.ScanFindingResponse;
import com.securescan.securescan.entity.VulnerabilityFinding;
import com.securescan.securescan.repository.ScanHistoryRepository;
import com.securescan.securescan.repository.VulnerabilityFindingRepository;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/scans")
public class ScanResultController {

    private final ScanHistoryRepository scanHistoryRepository;
    private final VulnerabilityFindingRepository findingRepository;

    public ScanResultController(
            ScanHistoryRepository scanHistoryRepository,
            VulnerabilityFindingRepository findingRepository) {

        this.scanHistoryRepository = scanHistoryRepository;
        this.findingRepository = findingRepository;
    }

    @GetMapping("/{scanId}/findings")
    public ResponseEntity<List<ScanFindingResponse>> getFindings(
            @PathVariable Long scanId) {

        if (!scanHistoryRepository.existsById(scanId)) {
            return ResponseEntity.notFound().build();
        }

        List<VulnerabilityFinding> findings =
                findingRepository.findByScanHistoryId(scanId);

        List<ScanFindingResponse> response = findings.stream()
                .map(finding -> new ScanFindingResponse(
                        finding.getId(),
                        finding.getPackageName(),
                        finding.getInstalledVersion(),
                        finding.getVulnerabilityId(),
                        finding.getSummary(),
                        finding.getDetails(),
                        finding.getSeverity(),
                        finding.getFixedVersion()
                ))
                .toList();

        return ResponseEntity.ok(response);
    }
}
