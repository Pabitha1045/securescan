
package com.securescan.securescan.service;

import com.securescan.securescan.entity.GitHubRepository;
import com.securescan.securescan.entity.GitHubUser;
import com.securescan.securescan.github.MyRepositoryResponse;
import com.securescan.securescan.repository.GitHubRepositoryRepository;
import com.securescan.securescan.repository.GitHubUserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class GitHubRepositoryService {

    private final GitHubRepositoryRepository repositoryRepository;
    private final GitHubUserRepository userRepository;

    public GitHubRepositoryService(
            GitHubRepositoryRepository repositoryRepository,
            GitHubUserRepository userRepository) {
        this.repositoryRepository = repositoryRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public List<GitHubRepository> saveRepositories(
            Long githubId,
            List<MyRepositoryResponse> repositories) {

        GitHubUser user = userRepository.findByGithubId(githubId)
                .orElseThrow(() ->
                        new RuntimeException("GitHub user not found"));

        List<GitHubRepository> savedRepositories = new ArrayList<>();

        for (MyRepositoryResponse response : repositories) {

            GitHubRepository repository =
                    repositoryRepository.findByGithubRepoId(response.getId())
                            .orElse(new GitHubRepository());

            repository.setGithubRepoId(response.getId());
            repository.setName(response.getName());
            repository.setFullName(response.getFullName());
            repository.setHtmlUrl(response.getHtmlUrl());
            repository.setPrivate(response.isPrivate());
            repository.setDefaultBranch(response.getDefaultBranch());
            repository.setLanguage(response.getLanguage());
            repository.setGithubUser(user);

            savedRepositories.add(repositoryRepository.save(repository));
        }

        return savedRepositories;
    }

    public List<GitHubRepository> getRepositories(Long githubId) {
        return repositoryRepository.findByGithubUser_GithubId(githubId);
    }

    @Transactional
    public GitHubRepository enableMonitoring(Long githubRepoId, Long githubId) {

        GitHubRepository repository =
                repositoryRepository.findByGithubRepoId(githubRepoId)
                        .orElseThrow(() ->
                                new RuntimeException("Repository not found"));

        if (!repository.getGithubUser().getGithubId().equals(githubId)) {
            throw new RuntimeException(
                    "You are not authorized to monitor this repository");
        }

        repository.setMonitoringEnabled(true);

        return repositoryRepository.save(repository);
    }

    public List<GitHubRepository> getMonitoredRepositories() {
        return repositoryRepository.findByMonitoringEnabledTrue();
    }
}
