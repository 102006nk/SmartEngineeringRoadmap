package com.roadmap.integration;

import java.util.OptionalInt;

/**
 * Implemented by the application's authentication module to expose the current authenticated student.
 */
@FunctionalInterface
public interface AuthenticatedStudentIdProvider {
    OptionalInt getCurrentStudentId();
}
