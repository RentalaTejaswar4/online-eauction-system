package com.eauction.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.eauction.dto.AuthResponse;
import com.eauction.entity.OAuthAccount;
import com.eauction.entity.Role;
import com.eauction.entity.RoleName;
import com.eauction.entity.User;
import com.eauction.repository.OAuthAccountRepository;
import com.eauction.repository.RoleRepository;
import com.eauction.repository.UserRepository;
import com.eauction.security.JwtService;

@ExtendWith(MockitoExtension.class)
class OAuthLoginServiceTest {

    @Mock
    private OAuthAccountRepository oauthAccountRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private AuctionService auctionService;

    private OAuthLoginService service;
    private User user;

    @BeforeEach
    void setUp() {
        service = new OAuthLoginService(oauthAccountRepository, userRepository, roleRepository,
                passwordEncoder, jwtService, auctionService);
        user = new User("oauth_bidder", "bidder@example.com", "password-hash", "Bid", "Der");
        user.setRoles(Set.of(new Role(RoleName.BUYER)));
    }

    @Test
    void createsBuyerAccountAndLinksVerifiedProviderIdentity() {
        Role buyerRole = new Role(RoleName.BUYER);
        when(oauthAccountRepository.findByProviderAndProviderSubject("google", "google-subject"))
                .thenReturn(Optional.empty());
        when(userRepository.findByEmailIgnoreCase("bidder@example.com")).thenReturn(Optional.empty());
        when(userRepository.existsByUsername("oauth_bidder")).thenReturn(false);
        when(roleRepository.findByName(RoleName.BUYER)).thenReturn(Optional.of(buyerRole));
        when(passwordEncoder.encode(any(String.class))).thenReturn("password-hash");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(jwtService.generateToken(any(User.class))).thenReturn("jwt-token");

        AuthResponse response = service.login("google", "google-subject", "Bidder@example.com",
                true, "Bid", "Der");

        assertEquals("oauth_bidder", response.username());
        assertEquals(Set.of("BUYER"), response.roles());
        verify(userRepository).save(any(User.class));
        verify(oauthAccountRepository).save(any(OAuthAccount.class));
        verify(auctionService).createDemoAuctionsIfNeeded(any(User.class));
    }

    @Test
    void rejectsNewAccountWithoutVerifiedEmail() {
        when(oauthAccountRepository.findByProviderAndProviderSubject("google", "google-subject"))
                .thenReturn(Optional.empty());

        assertThrows(OAuth2AuthenticationException.class,
                () -> service.login("google", "google-subject", "bidder@example.com",
                        false, "Bid", "Der"));

        verify(userRepository, never()).save(any(User.class));
        verify(oauthAccountRepository, never()).save(any(OAuthAccount.class));
    }

    @Test
    void linksVerifiedProviderToExistingAccountByEmail() {
        when(oauthAccountRepository.findByProviderAndProviderSubject("google", "google-subject"))
                .thenReturn(Optional.empty());
        when(userRepository.findByEmailIgnoreCase("bidder@example.com")).thenReturn(Optional.of(user));
        when(jwtService.generateToken(user)).thenReturn("jwt-token");

        AuthResponse response = service.login("google", "google-subject",
                "bidder@example.com", true, "Bid", "Der");

        assertEquals("oauth_bidder", response.username());
        verify(userRepository, never()).save(any(User.class));
        verify(oauthAccountRepository).save(any(OAuthAccount.class));
    }

    @Test
    void doesNotAutomaticallyLinkSocialProviderToAdministratorAccount() {
        user.setRoles(Set.of(new Role(RoleName.ADMIN)));
        when(oauthAccountRepository.findByProviderAndProviderSubject("google", "google-subject"))
                .thenReturn(Optional.empty());
        when(userRepository.findByEmailIgnoreCase("bidder@example.com")).thenReturn(Optional.of(user));

        assertThrows(OAuth2AuthenticationException.class,
                () -> service.login("google", "google-subject", "bidder@example.com",
                        true, "Bid", "Der"));

        verify(oauthAccountRepository, never()).save(any(OAuthAccount.class));
    }

    @Test
    void reusesPreviouslyLinkedProviderIdentity() {
        when(oauthAccountRepository.findByProviderAndProviderSubject("google", "google-subject"))
                .thenReturn(Optional.of(new OAuthAccount("google", "google-subject", user)));
        when(jwtService.generateToken(user)).thenReturn("jwt-token");

        AuthResponse response = service.login("google", "google-subject",
                null, false, null, null);

        assertEquals("oauth_bidder", response.username());
        verify(userRepository, never()).save(any(User.class));
        verify(oauthAccountRepository, never()).save(any(OAuthAccount.class));
        verify(auctionService).createDemoAuctionsIfNeeded(user);
    }
}
