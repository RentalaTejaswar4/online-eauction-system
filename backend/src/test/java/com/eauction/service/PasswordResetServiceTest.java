package com.eauction.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import org.mockito.Mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpEntity;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.client.RestTemplate;

import com.eauction.entity.PasswordResetToken;
import com.eauction.entity.User;
import com.eauction.exception.ResourceNotFoundException;
import com.eauction.repository.PasswordResetTokenRepository;
import com.eauction.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class PasswordResetServiceTest {

    private static final String BREVO_API_URL = String.join("", "https://", "api.", "brevo.com", "/v3/smtp/email");

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordResetTokenRepository tokenRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private RestTemplate restTemplate;

    private PasswordResetService service;
    private User user;

    @BeforeEach
    void setUp() {
        service = new PasswordResetService(userRepository, tokenRepository, passwordEncoder, restTemplate,
                "https://eauction.example", "no-reply@eauction.example", "test-api-key");
        user = new User("bidder", "bidder@example.com", "old-hash", "Bid", "Der");
    }

    @Test
    void requestResetSendsTimeLimitedLinkForMatchingEmail() {
        when(userRepository.findByEmailIgnoreCase("bidder@example.com")).thenReturn(Optional.of(user));
        when(restTemplate.postForEntity(eq(BREVO_API_URL), any(HttpEntity.class), eq(String.class)))
                .thenReturn(ResponseEntity.ok("ok"));

        service.requestReset("bidder@example.com");

        ArgumentCaptor<HttpEntity> request = ArgumentCaptor.forClass(HttpEntity.class);
        verify(restTemplate).postForEntity(eq(BREVO_API_URL), request.capture(), eq(String.class));
        Map<?, ?> body = (Map<?, ?>) request.getValue().getBody();
        List<?> recipients = (List<?>) body.get("to");
        assertEquals("bidder@example.com", ((Map<?, ?>) recipients.get(0)).get("email"));
        assertEquals("no-reply@eauction.example", ((Map<?, ?>) body.get("sender")).get("email"));
        assertTrue(((String) body.get("textContent")).contains("/reset-password?token="));
        verify(tokenRepository).deleteByUser(user);
        verify(tokenRepository).save(any(PasswordResetToken.class));
    }

    @Test
    void requestResetDoesNotSendEmailForUnknownAddress() {
        when(userRepository.findByEmailIgnoreCase("missing@example.com")).thenReturn(Optional.empty());

        service.requestReset("missing@example.com");

        verifyNoInteractions(restTemplate, tokenRepository);
    }

    @Test
    void resetPasswordUpdatesPasswordAndConsumesToken() throws Exception {
        String rawToken = "one-time-token";
        String tokenHash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(rawToken.getBytes(StandardCharsets.UTF_8)));
        when(tokenRepository.findByTokenHashAndExpiresAtAfter(eq(tokenHash), any(Instant.class)))
                .thenReturn(Optional.of(new PasswordResetToken(user, tokenHash, Instant.now().plusSeconds(60))));
        when(passwordEncoder.encode("new-password")).thenReturn("new-hash");

        service.resetPassword(rawToken, "new-password");

        assertEquals("new-hash", user.getPassword());
        verify(userRepository).save(user);
        verify(tokenRepository).deleteByUser(user);
    }

    @Test
    void resetPasswordRejectsUnknownOrExpiredToken() {
        when(tokenRepository.findByTokenHashAndExpiresAtAfter(any(String.class), any(Instant.class)))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.resetPassword("expired-token", "new-password"));

        verify(passwordEncoder, never()).encode(any(String.class));
        verify(userRepository, never()).save(any(User.class));
    }
}
