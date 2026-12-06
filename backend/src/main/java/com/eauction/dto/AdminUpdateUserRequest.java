package com.eauction.dto;

import java.util.Set;

import com.eauction.entity.RoleName;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

public record AdminUpdateUserRequest(
        @NotBlank @Email @Size(max = 120) String email,
        @NotBlank @Size(max = 80) String firstName,
        @NotBlank @Size(max = 80) String lastName,
        @NotEmpty Set<RoleName> roles) {
}
