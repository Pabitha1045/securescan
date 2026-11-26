
package com.securescan.securescan.repository;

import com.securescan.securescan.entity.GitHubRepository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface GitHubRepositoryRepository
        extends JpaRepository<GitHubRepository, Long> {

    // Find repository using GitHub's repository ID
    Optional<GitHubRepository> findByGithubRepoId(Long githubRepoId);

    // Find repository using owner/repository name
    Optional<GitHubRepository> findByFullName(String fullName);

    // Get all repositories belonging to a GitHub user
    List<GitHubRepository> findByGithubUser_GithubId(Long githubId);

    // Check whether a repository is already stored
    boolean existsByGithubRepoId(Long githubRepoId);

    // Get repositories with daily monitoring enabled
    List<GitHubRepository> findByMonitoringEnabledTrue();
}
