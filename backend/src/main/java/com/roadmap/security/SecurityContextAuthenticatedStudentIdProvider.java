package com.roadmap.security;

import java.util.OptionalInt;

import org.springframework.stereotype.Component;

import com.roadmap.integration.AuthenticatedStudentIdProvider;

@Component
public class SecurityContextAuthenticatedStudentIdProvider
        implements AuthenticatedStudentIdProvider {
    private final AuthenticatedUserIdProvider userIdProvider;

    public SecurityContextAuthenticatedStudentIdProvider(
            AuthenticatedUserIdProvider userIdProvider) {
        this.userIdProvider = userIdProvider;
    }

    @Override
    public OptionalInt getCurrentStudentId() {
        return OptionalInt.of(userIdProvider.getAuthenticatedUserId());
    }
}
