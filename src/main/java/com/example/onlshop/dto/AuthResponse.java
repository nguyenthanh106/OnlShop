package com.example.onlshop.dto;

public record AuthResponse(
        String tokenType,
        String accessToken,
        long expiresInMs,
        String refreshToken,
        UserResponse user
) {
}
