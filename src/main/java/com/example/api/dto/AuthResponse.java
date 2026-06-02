package com.example.api.dto;

public record AuthResponse(String accessToken, String tokenType, long expiresInSeconds) {
}
