package com.privacyassistant.security;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class AuthDtos {

    public record RegisterRequest(
            @NotBlank @Size(min = 2, max = 120) String name,
            @NotBlank @Email String email,
            @NotBlank @Size(min = 6, max = 100) String password
    ) {}

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password
    ) {}

    public record UserSummary(
            Long id,
            String userCode,
            String name,
            String email,
            String role,
            double maxEpsilonBudget,
            double spentEpsilon,
            double remainingEpsilon,
            double defaultEpsilon,
            int queryCount,
            int maxQueries,
            String preferredMechanism
    ) {}

    public record AuthResponse(
            String message,
            String token,
            UserSummary user
    ) {}
}
