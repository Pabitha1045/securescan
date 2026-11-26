
package com.securescan.securescan.repository;

import com.securescan.securescan.entity.GitHubUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface GitHubUserRepository
        extends JpaRepository<GitHubUser, Long> {

    Optional<GitHubUser> findByGithubId(Long githubId);

    Optional<GitHubUser> findByUsername(String username);
}
