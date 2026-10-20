package org.compedia.security.authentication.jwt.dto;

public record TokenResponse(String accessToken, String refreshToken, String role) {
}
