package com.roadmap.integration;

import java.util.OptionalInt;

final class TestAuthenticatedStudentIdProvider implements AuthenticatedStudentIdProvider {
    @Override
    public OptionalInt getCurrentStudentId() {
        return OptionalInt.of(42);
    }
}
