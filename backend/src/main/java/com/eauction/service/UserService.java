package com.eauction.service;

import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.eauction.dto.AdminUpdateUserRequest;
import com.eauction.dto.ChangePasswordRequest;
import com.eauction.dto.MessageResponse;
import com.eauction.dto.UpdateProfileRequest;
import com.eauction.dto.UserResponse;
import com.eauction.entity.Role;
import com.eauction.entity.RoleName;
import com.eauction.entity.User;
import com.eauction.exception.DuplicateResourceException;
import com.eauction.exception.ResourceNotFoundException;
import com.eauction.repository.AuctionRepository;
import com.eauction.repository.BidRepository;
import com.eauction.repository.RoleRepository;
import com.eauction.repository.UserRepository;
import com.eauction.repository.WatchlistRepository;

@Service
@Transactional
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final AuctionRepository auctionRepository;
    private final BidRepository bidRepository;
    private final WatchlistRepository watchlistRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailVerificationService emailVerificationService;
    private final PasswordResetService passwordResetService;

    public UserService(UserRepository userRepository, RoleRepository roleRepository,
            AuctionRepository auctionRepository, BidRepository bidRepository,
            WatchlistRepository watchlistRepository, PasswordEncoder passwordEncoder,
            EmailVerificationService emailVerificationService, PasswordResetService passwordResetService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.auctionRepository = auctionRepository;
        this.bidRepository = bidRepository;
        this.watchlistRepository = watchlistRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailVerificationService = emailVerificationService;
        this.passwordResetService = passwordResetService;
    }

    @Transactional(readOnly = true)
    public UserResponse getProfile(User user) {
        return toResponse(getUser(user.getId()));
    }

    public UserResponse updateProfile(User user, UpdateProfileRequest request) {
        User current = getUser(user.getId());
        userRepository.findByEmailIgnoreCase(request.email())
                .filter(existing -> !existing.getId().equals(current.getId()))
                .ifPresent(existing -> {
                    throw new DuplicateResourceException("Email is already registered");
                });
        current.setEmail(request.email().trim().toLowerCase());
        current.setFirstName(request.firstName().trim());
        current.setLastName(request.lastName().trim());
        return toResponse(current);
    }

    public void changePassword(User user, ChangePasswordRequest request) {
        User current = getUser(user.getId());
        if (!passwordEncoder.matches(request.currentPassword(), current.getPassword())) {
            throw new IllegalArgumentException("Current password is incorrect");
        }
        current.setPassword(passwordEncoder.encode(request.newPassword()));
    }

    @Transactional(readOnly = true)
    public java.util.List<UserResponse> getAllUsers() {
        return userRepository.findAll().stream().map(this::toResponse).toList();
    }

    public UserResponse adminUpdate(Long userId, AdminUpdateUserRequest request, User administrator) {
        User user = getUser(userId);
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        userRepository.findByEmailIgnoreCase(email)
                .filter(existing -> !existing.getId().equals(user.getId()))
                .ifPresent(existing -> {
                    throw new DuplicateResourceException("Email is already registered");
                });

        Set<RoleName> requestedRoles = request.roles();
        if (hasRole(user, RoleName.ADMIN) && !requestedRoles.contains(RoleName.ADMIN)) {
            if (userRepository.countByRoleName(RoleName.ADMIN) <= 1) {
                throw new IllegalStateException("The last administrator role cannot be removed");
            }
            if (user.isEnabled() && userRepository.countActiveVerifiedByRoleName(RoleName.ADMIN) <= 1) {
                throw new IllegalStateException("The last active administrator role cannot be removed");
            }
        }

        boolean emailChanged = !user.getEmail().equalsIgnoreCase(email);
        if (emailChanged && hasRole(user, RoleName.ADMIN)
                && user.isEnabled()
                && userRepository.countActiveVerifiedByRoleName(RoleName.ADMIN) <= 1) {
            throw new IllegalStateException("Add another active administrator before changing this email");
        }

        user.setFirstName(request.firstName().trim());
        user.setLastName(request.lastName().trim());
        user.setEmail(email);
        Set<Role> roles = requestedRoles.stream()
                .map(roleName -> roleRepository.findByName(roleName)
                        .orElseThrow(() -> new IllegalStateException("Account role is not configured")))
                .collect(Collectors.toSet());
        user.setRoles(roles);

        if (emailChanged) {
            user.setEmailVerified(false);
            emailVerificationService.sendVerificationEmail(user);
        }
        return toResponse(user);
    }

    public UserResponse setStatus(Long userId, boolean active, User administrator) {
        User user = getUser(userId);
        if (!active && user.getId().equals(administrator.getId())) {
            throw new IllegalStateException("You cannot deactivate your own administrator account");
        }
        if (!active && hasRole(user, RoleName.ADMIN) && user.isEnabled()
                && userRepository.countActiveVerifiedByRoleName(RoleName.ADMIN) <= 1) {
            throw new IllegalStateException("The last active administrator cannot be deactivated");
        }
        user.setActive(active);
        return toResponse(user);
    }

    public MessageResponse sendPasswordResetLink(Long userId) {
        User user = getUser(userId);
        passwordResetService.requestReset(user.getEmail());
        return new MessageResponse("A password-reset link has been sent to the user's registered email.");
    }

    public void delete(Long userId, User administrator) {
        User user = getUser(userId);
        if (user.getId().equals(administrator.getId())) {
            throw new IllegalStateException("You cannot delete your own administrator account");
        }
        if (hasRole(user, RoleName.ADMIN) && userRepository.countByRoleName(RoleName.ADMIN) <= 1) {
            throw new IllegalStateException("The last administrator account cannot be deleted");
        }
        if (hasRole(user, RoleName.ADMIN) && user.isEnabled()
                && userRepository.countActiveVerifiedByRoleName(RoleName.ADMIN) <= 1) {
            throw new IllegalStateException("The last active administrator account cannot be deleted");
        }
        if (auctionRepository.existsBySellerOrWinnerId(userId)
                || bidRepository.existsByBidderId(userId)
                || watchlistRepository.existsByUserId(userId)) {
            throw new IllegalStateException(
                    "This account has auction or bid activity and cannot be permanently deleted; deactivate it instead");
        }
        userRepository.delete(user);
    }

    private User getUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
    }

    private boolean hasRole(User user, RoleName roleName) {
        return user.getRoles().stream().anyMatch(role -> role.getName() == roleName);
    }

    private UserResponse toResponse(User user) {
        return new UserResponse(user.getId(), user.getUsername(), user.getEmail(), user.getFirstName(),
                user.getLastName(), user.isActive(), user.isEmailVerified(), user.getRoles().stream()
                        .map(role -> role.getName().name()).collect(Collectors.toUnmodifiableSet()),
                user.getCreatedAt());
    }
}
