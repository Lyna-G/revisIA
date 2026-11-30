package com.revisia.user_service.dto;

import com.revisia.user_service.model.Role;
import com.revisia.user_service.model.User;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class AuthDtos {

    public record RegisterRequest(
            @NotBlank String fullName,
            @Email @NotBlank String email,
            @Size(min = 6) String password,
            @NotNull Role role) {}

    public record LoginRequest(@Email @NotBlank String email, @NotBlank String password) {}

    public record AuthResponse(String token, Long id, String fullName,
                               String email, String role, String avatarUrl) {}

    public record UserDto(Long id, String fullName, String email, String role, String avatarUrl) {
        public static UserDto from(User u) {
            return new UserDto(u.getId(), u.getFullName(), u.getEmail(),
                               u.getRole().name(), u.getAvatarUrl());
        }
    }
}
