package com.smartengineering.desktop;

import com.smartengineering.desktop.model.AuthSession;
import com.smartengineering.desktop.Main.DashboardDestination;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MainRoutingTest {

    @Test
    void routesAdminSessionsToTheAdminDashboard() {
        assertEquals(
                DashboardDestination.ADMIN,
                Main.dashboardDestination(session("ADMIN"))
        );
    }

    @Test
    void routesStudentSessionsToTheExistingStudentDashboard() {
        assertEquals(
                DashboardDestination.STUDENT,
                Main.dashboardDestination(session("STUDENT"))
        );
    }

    @Test
    void doesNotRouteAnUnknownRoleToTheStudentDashboard() {
        assertEquals(
                DashboardDestination.UNSUPPORTED,
                Main.dashboardDestination(session("UNKNOWN"))
        );
    }

    private AuthSession session(String role) {
        return new AuthSession(
                "test-session",
                27,
                "Test User",
                "test@example.invalid",
                role,
                Instant.now().plusSeconds(600)
        );
    }
}
