package com.eauction.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import com.eauction.entity.EmailVerificationToken;
import com.eauction.entity.User;
import com.eauction.exception.ResourceNotFoundException;
import com.eauction.repository.EmailVerificationTokenRepository;
import com.eauction.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class EmailVerificationServiceTest {

    @Mock
    private EmailVerificationTokenRepository tokenRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private JavaMailSender mailSender;

    private EmailVerificationService service;
    private User user;

    @BeforeEach
    void setUp() {
        service = new EmailVerificationService(tokenRepository, userRepository, mailSender,
                "https://eauction.example/", "sender@outlook.com");
        user = new User("bidder", "bidder@gmail.com", "password-hash", "Bid", "Der");
        user.setEmailVerified(false);
    }

    @Test
    void sendsVerificationLinkToAnyValidRecipientDomain() {
        service.sendVerificationEmail(user);

        ArgumentCaptor<SimpleMailMessage> message = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(message.capture());
        assertEquals("bidder@gmail.com", message.getValue().getTo()[0]);
        assertTrue(message.getValue().getText().contains("https://eauction.example/verify-email?token="));
        verify(tokenRepository).save(any(EmailVerificationToken.class));
    }

    @Test
    void validTokenVerifiesEmailAndIsConsumed() throws Exception {
        String rawToken = "email-verification-token";
        String tokenHash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(rawToken.getBytes(StandardCharsets.UTF_8)));
        when(tokenRepository.findByTokenHashAndExpiresAtAfter(eq(tokenHash), any(Instant.class)))
                .thenReturn(Optional.of(new EmailVerificationToken(user, tokenHash, Instant.now().plusSeconds(60))));

        service.verifyEmail(rawToken);

        assertTrue(user.isEmailVerified());
        assertTrue(user.isEnabled());
        verify(userRepository).save(user);
        verify(tokenRepository).deleteByUser(user);
    }

    @Test
    void invalidTokenCannotVerifyEmail() {
        when(tokenRepository.findByTokenHashAndExpiresAtAfter(any(String.class), any(Instant.class)))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.verifyEmail("invalid-token"));

        assertFalse(user.isEmailVerified());
        assertFalse(user.isEnabled());
    }
}
