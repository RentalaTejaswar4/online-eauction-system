package com.eauction.service;

import java.util.Set;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.eauction.dto.AuthResponse;
import com.eauction.dto.LoginRequest;
import com.eauction.dto.MessageResponse;
import com.eauction.dto.RegisterRequest;
import com.eauction.entity.Role;
import com.eauction.entity.RoleName;
import com.eauction.entity.User;
import com.eauction.exception.DuplicateResourceException;
import com.eauction.repository.RoleRepository;
import com.eauction.repository.UserRepository;
import com.eauction.security.JwtService;

@Service
@Transactional
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final AuctionService auctionService;
    private final EmailVerificationService emailVerificationService;

    public AuthService(UserRepository userRepository, RoleRepository roleRepository,
            PasswordEncoder passwordEncoder, AuthenticationManager authenticationManager,
            JwtService jwtService, AuctionService auctionService,
            EmailVerificationService emailVerificationService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.auctionService = auctionService;
        this.emailVerificationService = emailVerificationService;
    }

    public MessageResponse register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.username())) {
            throw new DuplicateResourceException("Username is already registered");
        }
        if (userRepository.existsByEmailIgnoreCase(request.email())) {
            throw new DuplicateResourceException("Email is already registered");
        }
        RoleName roleName = RoleName.valueOf(request.accountType());
        Role accountRole = roleRepository.findByName(roleName)
            .orElseThrow(() -> new IllegalStateException("Default account role is not configured"));
        User user = new User(request.username().trim(), request.email().trim().toLowerCase(),
                passwordEncoder.encode(request.password()), request.firstName().trim(), request.lastName().trim());
        user.setEmailVerified(false);
        user.setRoles(Set.of(accountRole));
        User savedUser = userRepository.save(user);
        emailVerificationService.sendVerificationEmail(savedUser);
        return new MessageResponse("A verification link has been sent to your email address.");
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.username(), request.password()));
        User user = (User) authentication.getPrincipal();
        auctionService.createDemoAuctionsIfNeeded(user);
        return toResponse(user);
    }

    private AuthResponse toResponse(User user) {
        return new AuthResponse(jwtService.generateToken(user), "Bearer", user.getId(),
                user.getUsername(), user.getRoles().stream().map(role -> role.getName().name()).collect(java.util.stream.Collectors.toUnmodifiableSet()));
    }
}
