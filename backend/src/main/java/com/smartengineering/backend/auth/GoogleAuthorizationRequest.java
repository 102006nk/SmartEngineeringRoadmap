package com.smartengineering.backend.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record GoogleAuthorizationRequest(
        @NotBlank @Pattern(regexp = "[0-9]+-[A-Za-z0-9_-]+\\.apps\\.googleusercontent\\.com")
        String clientId,
        @NotBlank @Size(max = 4096) String code,
        @NotBlank @Size(max = 512) String redirectUri,
        @NotBlank @Pattern(regexp = "[A-Za-z0-9._~-]{43,128}") String codeVerifier,
        @NotBlank @Size(max = 128) String nonce) {
}
