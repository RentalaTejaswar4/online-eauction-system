package com.eauction.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.eauction.dto.ChangePasswordRequest;
import com.eauction.dto.UpdateProfileRequest;
import com.eauction.dto.UserResponse;
import com.eauction.entity.User;
import com.eauction.service.UserService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/profile")
    public UserResponse getProfile(@AuthenticationPrincipal User user) {
        return userService.getProfile(requireUser(user));
    }

    @PutMapping("/profile")
    public UserResponse updateProfile(@AuthenticationPrincipal User user,
            @Valid @RequestBody UpdateProfileRequest request) {
        return userService.updateProfile(requireUser(user), request);
    }

    @PutMapping("/change-password")
    public void changePassword(@AuthenticationPrincipal User user,
            @Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(requireUser(user), request);
    }

    private User requireUser(User user) {
        if (user == null) {
            throw new org.springframework.security.authentication.AuthenticationCredentialsNotFoundException("Authentication is required");
        }
        return user;
    }
}
