package com.eauction.security;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.security.config.oauth2.client.CommonOAuth2Provider;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;

public class OptionalClientRegistrationRepository implements ClientRegistrationRepository {

    private final Map<String, ClientRegistration> registrations = new LinkedHashMap<>();

    public OptionalClientRegistrationRepository(String googleClientId, String googleClientSecret,
            String githubClientId, String githubClientSecret) {
        addGoogle(googleClientId, googleClientSecret);
        addGitHub(githubClientId, githubClientSecret);
    }

    @Override
    public ClientRegistration findByRegistrationId(String registrationId) {
        return registrations.get(registrationId);
    }

    public List<String> getRegistrationIds() {
        return new ArrayList<>(registrations.keySet());
    }

    private void addGoogle(String clientId, String clientSecret) {
        if (!isConfigured("Google", clientId, clientSecret)) {
            return;
        }
        registrations.put("google", CommonOAuth2Provider.GOOGLE.getBuilder("google")
                .clientId(clientId)
                .clientSecret(clientSecret)
                .scope("openid", "profile", "email")
                .build());
    }

    private void addGitHub(String clientId, String clientSecret) {
        if (!isConfigured("GitHub", clientId, clientSecret)) {
            return;
        }
        registrations.put("github", CommonOAuth2Provider.GITHUB.getBuilder("github")
                .clientId(clientId)
                .clientSecret(clientSecret)
                .scope("read:user", "user:email")
                .build());
    }

    private boolean isConfigured(String provider, String clientId, String clientSecret) {
        boolean hasClientId = clientId != null && !clientId.isBlank();
        boolean hasClientSecret = clientSecret != null && !clientSecret.isBlank();
        if (hasClientId != hasClientSecret) {
            throw new IllegalStateException(provider + " OAuth requires both a client ID and client secret");
        }
        return hasClientId;
    }
}
