
package com.securescan.securescan.service;

import com.securescan.securescan.entity.GitHubUser;
import com.securescan.securescan.repository.GitHubUserRepository;

import org.springframework.stereotype.Service;

@Service
public class GitHubUserService {

    private final GitHubUserRepository gitHubUserRepository;

    public GitHubUserService(
            GitHubUserRepository gitHubUserRepository) {

        this.gitHubUserRepository = gitHubUserRepository;
    }

    public GitHubUser saveGitHubUser(
            Long githubId,
            String username,
            String avatarUrl) {

        GitHubUser user = gitHubUserRepository
                .findByGithubId(githubId)
                .orElse(new GitHubUser());

        user.setGithubId(githubId);
        user.setUsername(username);
        user.setAvatarUrl(avatarUrl);

        return gitHubUserRepository.save(user);
    }

    public GitHubUser getGitHubUser(Long githubId) {

        return gitHubUserRepository
                .findByGithubId(githubId)
                .orElseThrow(() ->
                        new RuntimeException("GitHub user not found"));
    }

    public boolean existsByGithubId(Long githubId) {

        return gitHubUserRepository
                .findByGithubId(githubId)
                .isPresent();
    }
}
