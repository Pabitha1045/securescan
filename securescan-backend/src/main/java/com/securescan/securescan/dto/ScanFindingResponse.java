
package com.securescan.securescan.dto;

public record ScanFindingResponse(
        Long id,
        String packageName,
        String installedVersion,
        String vulnerabilityId,
        String summary,
        String details,
        String cvssVector,
        String fixedVersion
) {
}
