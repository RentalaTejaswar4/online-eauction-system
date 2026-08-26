package com.eauction.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.eauction.dto.ChangePasswordRequest;
import com.eauction.dto.UpdateProfileRequest;
import com.eauction.dto.UserResponse;
import com.eauction.entity.User;
import com.eauction.exception.DuplicateResourceException;
import com.eauction.exception.ResourceNotFoundException;
import com.eauction.repository.UserRepository;

@Service
@Transactional
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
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

    public UserResponse setStatus(Long userId, boolean active) {
        User user = getUser(userId);
        user.setActive(active);
        return toResponse(user);
    }

    public void delete(Long userId) {
        userRepository.delete(getUser(userId));
    }

    private User getUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
    }

    private UserResponse toResponse(User user) {
        return new UserResponse(user.getId(), user.getUsername(), user.getEmail(), user.getFirstName(),
                user.getLastName(), user.isActive(), user.getRoles().stream()
                        .map(role -> role.getName().name()).collect(java.util.stream.Collectors.toUnmodifiableSet()),
                user.getCreatedAt());
    }
}
