package com.eauction.service;

import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.eauction.dto.AuthResponse;
import com.eauction.entity.OAuthAccount;
import com.eauction.entity.Role;
import com.eauction.entity.RoleName;
import com.eauction.entity.User;
import com.eauction.repository.OAuthAccountRepository;
import com.eauction.repository.RoleRepository;
import com.eauction.repository.UserRepository;
import com.eauction.security.JwtService;

@Service
@Transactional
public class OAuthLoginService {

    private final OAuthAccountRepository oauthAccountRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuctionService auctionService;

    public OAuthLoginService(OAuthAccountRepository oauthAccountRepository, UserRepository userRepository,
            RoleRepository roleRepository, @LazyPasswordEncoder passwordEncoder, JwtService jwtService,
            AuctionService auctionService) {
        this.oauthAccountRepository = oauthAccountRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.auctionService = auctionService;
    }

    public AuthResponse login(String provider, String subject, String email, boolean emailVerified,
            String firstName, String lastName) {
        if (provider == null || provider.isBlank() || subject == null || subject.isBlank()) {
            throw authenticationFailure("invalid_provider_identity", "The provider identity is incomplete");
        }
        User user = oauthAccountRepository.findByProviderAndProviderSubject(provider, subject)
                .map(OAuthAccount::getUser)
                .orElseGet(() -> createOrLinkUser(provider, subject, email, emailVerified, firstName, lastName));

        if (!user.isEnabled()) {
            throw authenticationFailure("account_disabled", "This account is disabled");
        }

        auctionService.createDemoAuctionsIfNeeded(user);
        return toResponse(user);
    }

    private User createOrLinkUser(String provider, String subject, String email, boolean emailVerified,
            String firstName, String lastName) {
        String normalizedEmail = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        if (!emailVerified || !normalizedEmail.contains("@") || normalizedEmail.length() > 120) {
            throw authenticationFailure("verified_email_required",
                    "A verified email address is required to create or link an account");
        }

        User user = userRepository.findByEmailIgnoreCase(normalizedEmail).orElse(null);
        if (user == null) {
            Role buyerRole = roleRepository.findByName(RoleName.BUYER)
                    .orElseThrow(() -> new IllegalStateException("Default account role is not configured"));
            user = new User(createUsername(normalizedEmail),
                    normalizedEmail,
                    passwordEncoder.encode(UUID.randomUUID() + UUID.randomUUID().toString()),
                    normalizeName(firstName, "Auction"),
                    normalizeName(lastName, "Member"));
            user.setEmailVerified(true);
            user.setRoles(Set.of(buyerRole));
            user = userRepository.save(user);
        } else {
            if (user.getRoles().stream().anyMatch(role -> role.getName() == RoleName.ADMIN)) {
                throw authenticationFailure("administrator_social_link_required",
                        "Administrator accounts cannot be linked automatically");
            }
            user.setEmailVerified(true);
        }

        oauthAccountRepository.save(new OAuthAccount(provider, subject, user));
        return user;
    }

    private String createUsername(String email) {
        String localPart = email.substring(0, email.indexOf('@'));
        String base = ("oauth_" + localPart)
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9._-]", "_");
        if (base.length() > 40) {
            base = base.substring(0, 40);
        }
        if (base.length() < 3) {
            base = "oauth_member";
        }

        String username = base;
        while (userRepository.existsByUsername(username)) {
            String suffix = "_" + UUID.randomUUID().toString().replace("-", "").substring(0, 8);
            username = base.substring(0, Math.min(base.length(), 50 - suffix.length())) + suffix;
        }
        return username;
    }

    private String normalizeName(String name, String fallback) {
        String normalized = name == null || name.isBlank() ? fallback : name.trim();
        return normalized.length() > 80 ? normalized.substring(0, 80) : normalized;
    }

    private AuthResponse toResponse(User user) {
        return new AuthResponse(jwtService.generateToken(user), "Bearer", user.getId(),
                user.getUsername(), user.getRoles().stream()
                        .map(role -> role.getName().name())
                        .collect(java.util.stream.Collectors.toUnmodifiableSet()));
    }

    private OAuth2AuthenticationException authenticationFailure(String code, String message) {
        return new OAuth2AuthenticationException(new OAuth2Error(code), message);
    }
}
