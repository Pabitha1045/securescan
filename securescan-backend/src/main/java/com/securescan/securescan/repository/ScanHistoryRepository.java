
package com.securescan.securescan.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.securescan.securescan.entity.ScanHistory;

@Repository
public interface ScanHistoryRepository
        extends JpaRepository<ScanHistory, Long> {

    // Dashboard: count completed scans
    long countByGithubRepoIdInAndStatusIgnoreCase(
            List<Long> githubRepoIds,
            String status
    );

    // Existing feature: get scan history for a repository
    List<ScanHistory> findByGithubRepoIdOrderByStartedAtDesc(
            Long githubRepoId
    );

    // Existing feature: get all scan history
    List<ScanHistory> findAllByOrderByStartedAtDesc();
}
