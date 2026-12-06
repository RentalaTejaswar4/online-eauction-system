package com.eauction.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.eauction.dto.AuthResponse;
import com.eauction.dto.LoginRequest;
import com.eauction.dto.MessageResponse;
import com.eauction.dto.RegisterRequest;
import com.eauction.entity.Auction;
import com.eauction.entity.Category;
import com.eauction.entity.Role;
import com.eauction.entity.RoleName;
import com.eauction.entity.User;
import com.eauction.repository.AuctionRepository;
import com.eauction.repository.CategoryRepository;
import com.eauction.repository.RoleRepository;
import com.eauction.repository.UserRepository;
import com.eauction.security.JwtService;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtService jwtService;

    @Mock
    private AuctionService auctionService;

    @Mock
    private EmailVerificationService emailVerificationService;

    @Mock
    private AuctionRepository auctionRepository;

    @Mock
    private CategoryRepository categoryRepository;

    private AuthService authService;
    private User user;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepository, roleRepository, passwordEncoder,
                authenticationManager, jwtService, auctionService, emailVerificationService);

        user = new User("demoUser", "demo@example.com", "secret", "Demo", "User");
        Role buyerRole = new Role(RoleName.BUYER);
        user.setRoles(Set.of(buyerRole));
    }

    @Test
    void loginCreatesDemoAuctionsForSignedInUser() {
        Authentication authentication = new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities());
        when(authenticationManager.authenticate(any())).thenReturn(authentication);
        when(jwtService.generateToken(user)).thenReturn("jwt-token");

        AuthResponse response = authService.login(new LoginRequest("demoUser", "secret"));

        assertEquals("demoUser", response.username());
        verify(auctionService).createDemoAuctionsIfNeeded(user);
    }

    @Test
    void registerSendsVerificationAndDoesNotCreateAnAuthenticatedSession() {
        Role buyerRole = new Role(RoleName.BUYER);
        when(userRepository.existsByUsername("newBidder")).thenReturn(false);
        when(userRepository.existsByEmailIgnoreCase("new@example.com")).thenReturn(false);
        when(roleRepository.findByName(RoleName.BUYER)).thenReturn(Optional.of(buyerRole));
        when(passwordEncoder.encode("password123")).thenReturn("password-hash");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        MessageResponse response = authService.register(new RegisterRequest(
                "newBidder", "new@example.com", "password123", "New", "Bidder", "BUYER"));

        assertEquals("A verification link has been sent to your email address.", response.message());
        verify(emailVerificationService).sendVerificationEmail(argThat(savedUser -> !savedUser.isEnabled()));
        verify(authenticationManager, never()).authenticate(any());
    }

    @Test
    void auctionServiceCreatesDemoAuctionsWhenInventoryIsLow() {
        Category category = new Category("Electronics");
        AuctionService service = new AuctionService(auctionRepository, categoryRepository, null);
        when(auctionRepository.count()).thenReturn(2L);
        when(categoryRepository.findAll()).thenReturn(List.of(category));

        service.createDemoAuctionsIfNeeded(user);

        verify(auctionRepository).saveAll(argThat((List<Auction> auctions) -> auctions.size() == 3));
    }
}
