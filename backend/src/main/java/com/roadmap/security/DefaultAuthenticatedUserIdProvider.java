package com.roadmap.security;

import com.smartengineering.backend.auth.AuthenticatedUser;

import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
@Profile("!roadmap")
public class DefaultAuthenticatedUserIdProvider
        implements AuthenticatedUserIdProvider {

    @Override
    public int getAuthenticatedUserId() {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
                || !authentication.isAuthenticated()
                || !(authentication.getPrincipal()
                instanceof AuthenticatedUser user)) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "An authenticated student identity is required."
            );
        }
        if (!"STUDENT".equals(user.role())
                || user.userId() <= 0
                || user.userId() > Integer.MAX_VALUE) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "A student account is required."
            );
        }
        return (int) user.userId();
    }
}
