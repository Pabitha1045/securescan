
package com.securescan.securescan.repository;

import com.securescan.securescan.entity.GitHubRepository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface GitHubRepositoryRepository
        extends JpaRepository<GitHubRepository, Long> {

    // Find a repository using its GitHub repository ID
    Optional<GitHubRepository> findByGithubRepoId(Long githubRepoId);

    // Find all repositories belonging to a GitHub user
    List<GitHubRepository> findByGithubUser_GithubId(Long githubId);

    // Check whether a repository already exists
    boolean existsByGithubRepoId(Long githubRepoId);
}
