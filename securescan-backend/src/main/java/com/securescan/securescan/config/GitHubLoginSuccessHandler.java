
package com.securescan.securescan.config;

import com.securescan.securescan.service.GitHubUserService;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class GitHubLoginSuccessHandler
        implements AuthenticationSuccessHandler {

    private final GitHubUserService gitHubUserService;

    public GitHubLoginSuccessHandler(
            GitHubUserService gitHubUserService) {

        this.gitHubUserService = gitHubUserService;
    }

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication)
            throws IOException, ServletException {

        OAuth2User oauthUser =
                (OAuth2User) authentication.getPrincipal();

        Long githubId = ((Number) oauthUser.getAttribute("id"))
                .longValue();

        String username = oauthUser.getAttribute("login");

        String avatarUrl = oauthUser.getAttribute("avatar_url");

        gitHubUserService.saveGitHubUser(
                githubId,
                username,
                avatarUrl
        );

        response.sendRedirect("/");
    }
}
