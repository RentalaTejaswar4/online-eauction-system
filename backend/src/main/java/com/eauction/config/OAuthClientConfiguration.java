package com.eauction.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.eauction.security.OptionalClientRegistrationRepository;

@Configuration
public class OAuthClientConfiguration {

    @Bean
    OptionalClientRegistrationRepository clientRegistrationRepository(
            @Value("${app.oauth.google.client-id:}") String googleClientId,
            @Value("${app.oauth.google.client-secret:}") String googleClientSecret,
            @Value("${app.oauth.github.client-id:}") String githubClientId,
            @Value("${app.oauth.github.client-secret:}") String githubClientSecret) {
        return new OptionalClientRegistrationRepository(
                googleClientId, googleClientSecret, githubClientId, githubClientSecret);
    }
}
