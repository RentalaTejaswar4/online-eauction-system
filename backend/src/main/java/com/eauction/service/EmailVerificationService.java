package com.eauction.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import com.eauction.entity.EmailVerificationToken;
import com.eauction.entity.User;
import com.eauction.exception.ResourceNotFoundException;
import com.eauction.repository.EmailVerificationTokenRepository;
import com.eauction.repository.UserRepository;

@Service
public class EmailVerificationService {

    private static final Duration TOKEN_LIFETIME = Duration.ofHours(24);
    private static final String BREVO_API_URL = String.join("", "https://", "api.", "brevo.com", "/v3/smtp/email");


    private final EmailVerificationTokenRepository tokenRepository;
    private final UserRepository userRepository;
    private final RestTemplate restTemplate;
    private final SecureRandom secureRandom = new SecureRandom();
    private final String frontendUrl;
    private final String fromAddress;
    private final String brevoApiKey;

    @Autowired
    public EmailVerificationService(EmailVerificationTokenRepository tokenRepository,
            UserRepository userRepository,
            @Value("${app.frontend-url}") String frontendUrl,
            @Value("${app.mail.from}") String fromAddress,
            @Value("${brevo.api.key:}") String brevoApiKey) {
        this(tokenRepository, userRepository, new RestTemplate(), frontendUrl, fromAddress, brevoApiKey);
    }

    // 6-argument constructor used by EmailVerificationServiceTest
    public EmailVerificationService(EmailVerificationTokenRepository tokenRepository,
            UserRepository userRepository,
            RestTemplate restTemplate,
            String frontendUrl,
            String fromAddress,
            String brevoApiKey) {
        this.tokenRepository = tokenRepository;
        this.userRepository = userRepository;
        this.restTemplate = restTemplate;
        this.frontendUrl = frontendUrl.replaceAll("/+$", "");
        this.fromAddress = fromAddress;
        this.brevoApiKey = brevoApiKey;
    }

    @Transactional
    public void sendVerificationEmail(User user) {
        byte[] tokenBytes = new byte[32];
        secureRandom.nextBytes(tokenBytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);
        tokenRepository.deleteByUser(user);
        tokenRepository.save(new EmailVerificationToken(user, hashToken(rawToken),
                Instant.now().plus(TOKEN_LIFETIME)));

        String subject = "Verify your eAuction email";
        String textBody = "Use this link within 24 hours to verify your email address:\n\n"
                + frontendUrl + "/verify-email?token=" + rawToken
                + "\n\nIf you did not create an eAuction account, you can ignore this email.";

        sendViaBrevo(user.getEmail(), subject, textBody);
    }

    private void sendViaBrevo(String toEmail, String subject, String textContent) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("api-key", brevoApiKey);

        Map<String, Object> body = new HashMap<>();
        body.put("sender", Map.of("name", "eAuction System", "email", fromAddress));
        body.put("to", List.of(Map.of("email", toEmail)));
        body.put("subject", subject);
        body.put("textContent", textContent);

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);
        ResponseEntity<String> response = restTemplate.postForEntity(BREVO_API_URL, request, String.class);

        if (!response.getStatusCode().is2xxSuccessful()) {
            throw new IllegalStateException("Failed to send verification email via Brevo: " + response.getStatusCode());
        }
    }

    @Transactional
    public void verifyEmail(String token) {
        EmailVerificationToken verificationToken = tokenRepository
                .findByTokenHashAndExpiresAtAfter(hashToken(token), Instant.now())
                .orElseThrow(() -> new ResourceNotFoundException("Email verification link is invalid or has expired"));

        User user = verificationToken.getUser();
        user.setEmailVerified(true);
        userRepository.save(user);
        tokenRepository.deleteByUser(user);
    }

    private String hashToken(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }
}
