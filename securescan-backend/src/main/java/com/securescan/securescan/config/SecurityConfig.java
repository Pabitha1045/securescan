package com.securescan.securescan.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    private final GitHubLoginSuccessHandler gitHubLoginSuccessHandler;

    public SecurityConfig(
            GitHubLoginSuccessHandler gitHubLoginSuccessHandler) {
        this.gitHubLoginSuccessHandler = gitHubLoginSuccessHandler;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/", "/error").permitAll()

                // Allow GitHub webhook without login
                .requestMatchers("/api/webhooks/github").permitAll()

                // These endpoints require authentication
                .requestMatchers(
                    "/api/github/my-repositories",
                    "/api/github/sync-repositories",
                    "/api/github/saved-repositories"
                ).authenticated()

                .requestMatchers("/api/**").permitAll()
                .anyRequest().authenticated()
            )

            .csrf(csrf -> csrf
                .ignoringRequestMatchers("/api/**")
            )

            .oauth2Login(oauth -> oauth
                .successHandler(gitHubLoginSuccessHandler)
            );

        return http.build();
    }
}