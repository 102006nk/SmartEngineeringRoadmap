package com.roadmap.security;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
@org.springframework.context.annotation.Profile("roadmap")
public class SecurityContextAuthenticatedUserIdProvider implements AuthenticatedUserIdProvider {
    @Override
    public int getAuthenticatedUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof AuthenticatedUserPrincipal principal)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "An authenticated user identity is required");
        }
        return principal.userId();
    }
}
