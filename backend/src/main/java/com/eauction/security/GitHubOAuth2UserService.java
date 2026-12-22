package com.eauction.security;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.RequestEntity;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequestEntityConverter;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Service
public class GitHubOAuth2UserService implements OAuth2UserService<OAuth2UserRequest, OAuth2User> {

    private final DefaultOAuth2UserService delegate = createDelegate();
    private final RestClient restClient = RestClient.create();

    private DefaultOAuth2UserService createDelegate() {
        DefaultOAuth2UserService userService = new DefaultOAuth2UserService();
        userService.setRequestEntityConverter(userRequest -> {
            RequestEntity<?> request = new OAuth2UserRequestEntityConverter().convert(userRequest);
            HttpHeaders headers = new HttpHeaders(request.getHeaders());
            headers.set(HttpHeaders.USER_AGENT, "online-eauction-system");
            return new RequestEntity<>(request.getBody(), headers, request.getMethod(), request.getUrl());
        });
        return userService;
    }

    @Override
    public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {
        OAuth2User user = delegate.loadUser(userRequest);
        if (!"github".equals(userRequest.getClientRegistration().getRegistrationId())) {
            return user;
        }

        List<Map<String, Object>> emails;
        try {
            emails = restClient.get()
                    .uri("https://api.github.com/user/emails")
                    .header(HttpHeaders.AUTHORIZATION,
                            "Bearer " + userRequest.getAccessToken().getTokenValue())
                    .header(HttpHeaders.ACCEPT, "application/vnd.github+json")
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
        } catch (RestClientException exception) {
            throw new OAuth2AuthenticationException(new OAuth2Error("github_email_unavailable"),
                    "Could not retrieve a verified GitHub email address", exception);
        }

        if (emails == null) {
            throw new OAuth2AuthenticationException(new OAuth2Error("github_email_unavailable"),
                    "Could not retrieve a verified GitHub email address");
        }

        Map<String, Object> verifiedEmail = emails.stream()
                .filter(email -> Boolean.TRUE.equals(email.get("verified")))
                .sorted((left, right) -> Boolean.compare(
                        !Boolean.TRUE.equals(left.get("primary")),
                        !Boolean.TRUE.equals(right.get("primary"))))
                .findFirst()
                .orElseThrow(() -> new OAuth2AuthenticationException(
                        new OAuth2Error("github_email_not_verified"),
                        "A verified GitHub email address is required"));

        Map<String, Object> attributes = new HashMap<>(user.getAttributes());
        attributes.put("email", verifiedEmail.get("email"));
        attributes.put("email_verified", true);
        return new DefaultOAuth2User(user.getAuthorities(), attributes, "id");
    }
}
