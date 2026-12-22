package com.eauction.security;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import com.eauction.dto.AuthResponse;
import com.eauction.service.OAuthLoginService;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class OAuthLoginSuccessHandler implements AuthenticationSuccessHandler {

    private final OAuthLoginService oauthLoginService;
    private final String frontendUrl;

    public OAuthLoginSuccessHandler(OAuthLoginService oauthLoginService,
            @Value("${app.frontend-url}") String frontendUrl) {
        this.oauthLoginService = oauthLoginService;
        this.frontendUrl = frontendUrl.replaceAll("/+$", "");
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
            Authentication authentication) throws IOException, ServletException {
        if (!(authentication instanceof OAuth2AuthenticationToken oauthAuthentication)) {
            redirectToLogin(response);
            return;
        }

        OAuth2User principal = oauthAuthentication.getPrincipal();
        String provider = oauthAuthentication.getAuthorizedClientRegistrationId();
        try {
            AuthResponse authResponse = oauthLoginService.login(provider,
                    getSubject(principal),
                    getAttribute(principal, "email"),
                    isEmailVerified(principal),
                    getFirstName(principal),
                    getLastName(principal));
            String encodedToken = URLEncoder.encode(authResponse.token(), StandardCharsets.UTF_8);
            response.sendRedirect(frontendUrl + "/oauth/callback#token=" + encodedToken);
        } catch (OAuth2AuthenticationException exception) {
            redirectToLogin(response);
        }
    }

    private String getSubject(OAuth2User principal) {
        if (principal instanceof OidcUser oidcUser) {
            return oidcUser.getSubject();
        }
        return getAttribute(principal, "id");
    }

    private String getAttribute(OAuth2User principal, String name) {
        Object value = principal.getAttributes().get(name);
        return value == null ? null : value.toString();
    }

    private boolean isEmailVerified(OAuth2User principal) {
        if (principal instanceof OidcUser oidcUser) {
            return Boolean.TRUE.equals(oidcUser.getEmailVerified());
        }
        return Boolean.TRUE.equals(principal.getAttributes().get("email_verified"));
    }

    private String getFirstName(OAuth2User principal) {
        String givenName = getAttribute(principal, "given_name");
        if (givenName != null && !givenName.isBlank()) {
            return givenName;
        }
        String displayName = getAttribute(principal, "name");
        return displayName == null || displayName.isBlank()
                ? null
                : displayName.trim().split("\\s+", 2)[0];
    }

    private String getLastName(OAuth2User principal) {
        String familyName = getAttribute(principal, "family_name");
        if (familyName != null && !familyName.isBlank()) {
            return familyName;
        }
        String displayName = getAttribute(principal, "name");
        if (displayName == null || displayName.isBlank()) {
            return null;
        }
        String[] parts = displayName.trim().split("\\s+", 2);
        return parts.length == 2 ? parts[1] : null;
    }

    private void redirectToLogin(HttpServletResponse response) throws IOException {
        response.sendRedirect(frontendUrl + "/login?oauthError=1");
    }
}
