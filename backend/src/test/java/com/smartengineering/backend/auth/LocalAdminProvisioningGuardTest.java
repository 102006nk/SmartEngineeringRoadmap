package com.smartengineering.backend.auth;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LocalAdminProvisioningGuardTest {

    private static final String LOCAL_DATABASE_URL =
            "jdbc:mysql://localhost:3306/smart_engineering_roadmap";

    @Test
    void acceptsOnlyTheExplicitLocalNonWebProvisioningConfiguration() {
        assertDoesNotThrow(() -> validate(
                new String[] {LocalAdminProvisioningGuard.PROFILE},
                "true",
                LOCAL_DATABASE_URL,
                "none",
                false
        ));
    }

    @Test
    void refusesNormalAndProductionProfiles() {
        assertThrows(IllegalStateException.class, () -> validate(
                new String[0],
                "true",
                LOCAL_DATABASE_URL,
                "none",
                false
        ));
        assertThrows(IllegalStateException.class, () -> validate(
                new String[] {"test"},
                "true",
                LOCAL_DATABASE_URL,
                "none",
                false
        ));
        assertThrows(IllegalStateException.class, () -> validate(
                new String[] {"production"},
                "true",
                LOCAL_DATABASE_URL,
                "none",
                false
        ));
    }

    @Test
    void refusesMissingOptIn() {
        assertThrows(IllegalStateException.class, () -> validate(
                new String[] {LocalAdminProvisioningGuard.PROFILE},
                null,
                LOCAL_DATABASE_URL,
                "none",
                false
        ));
        assertThrows(IllegalStateException.class, () -> validate(
                new String[] {LocalAdminProvisioningGuard.PROFILE},
                "false",
                LOCAL_DATABASE_URL,
                "none",
                false
        ));
    }

    @Test
    void refusesNonLocalDatabaseTargets() {
        assertThrows(IllegalStateException.class, () -> validate(
                new String[] {LocalAdminProvisioningGuard.PROFILE},
                "true",
                "jdbc:mysql://db.example.test:3306/smart_engineering_roadmap",
                "none",
                false
        ));
        assertThrows(IllegalStateException.class, () -> validate(
                new String[] {LocalAdminProvisioningGuard.PROFILE},
                "true",
                "jdbc:mysql://localhost:3306/production",
                "none",
                false
        ));
    }

    @Test
    void refusesWebApplicationMode() {
        assertThrows(IllegalStateException.class, () -> validate(
                new String[] {LocalAdminProvisioningGuard.PROFILE},
                "true",
                LOCAL_DATABASE_URL,
                "servlet",
                false
        ));
        assertThrows(IllegalStateException.class, () -> validate(
                new String[] {LocalAdminProvisioningGuard.PROFILE},
                "true",
                LOCAL_DATABASE_URL,
                "none",
                true
        ));
    }

    @Test
    void refusesWhenDatabaseInitializationIsEnabled() {
        assertThrows(
                IllegalStateException.class,
                () -> LocalAdminProvisioningGuard.validate(
                        new String[] {LocalAdminProvisioningGuard.PROFILE},
                        "true",
                        LOCAL_DATABASE_URL,
                        "none",
                        "always",
                        false
                )
        );
    }

    @Test
    void verifiesTheActualDatasourceConnectionTarget() {
        DriverManagerDataSource dataSource = new DriverManagerDataSource(
                "jdbc:h2:mem:provisioning_guard_test",
                "sa",
                ""
        );

        assertThrows(
                IllegalStateException.class,
                () -> LocalAdminProvisioningGuard
                        .verifyDataSourceTarget(dataSource)
        );
    }

    private void validate(
            String[] profiles,
            String optIn,
            String databaseUrl,
            String webApplicationType,
            boolean webApplicationContext) {
        LocalAdminProvisioningGuard.validate(
                profiles,
                optIn,
                databaseUrl,
                webApplicationType,
                "never",
                webApplicationContext
        );
    }
}
