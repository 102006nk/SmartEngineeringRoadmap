package com.smartengineering.backend.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record GitHubAuthorizationRequest(
        @NotBlank @Size(max = 4096) String code,
        @NotBlank @Size(max = 512) String redirectUri,
        @NotBlank @Pattern(regexp = "[A-Za-z0-9._~-]{43,128}") String codeVerifier,
        @NotBlank @Size(max = 128) String clientId) {
}
