package com.smartengineering.backend.auth;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.regex.Pattern;

import javax.sql.DataSource;

import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.Environment;
import org.springframework.web.context.WebApplicationContext;

final class LocalAdminProvisioningGuard {

    static final String PROFILE = "local-admin-provisioning";
    static final String OPT_IN_PROPERTY =
            "ROADMAP_ALLOW_LOCAL_ADMIN_PROVISIONING";
    static final String DATABASE_URL_PROPERTY = "spring.datasource.url";
    static final String WEB_APPLICATION_TYPE_PROPERTY =
            "spring.main.web-application-type";
    static final String SQL_INIT_MODE_PROPERTY = "spring.sql.init.mode";

    private static final Pattern ALLOWED_DATABASE_URL = Pattern.compile(
            "^(?i:jdbc:mysql://(?:localhost|127\\.0\\.0\\.1):3306/)"
                    + "smart_engineering_roadmap$"
    );

    private LocalAdminProvisioningGuard() {
    }

    static void validate(
            String[] activeProfiles,
            String optIn,
            String databaseUrl,
            String webApplicationType,
            String sqlInitMode,
            boolean webApplicationContext) {
        if (activeProfiles == null
                || activeProfiles.length != 1
                || !PROFILE.equals(activeProfiles[0])) {
            throw new IllegalStateException(
                    "Local ADMIN provisioning is not enabled for this profile."
            );
        }
        if (!"true".equals(optIn)) {
            throw new IllegalStateException(
                    "Local ADMIN provisioning requires explicit opt-in."
            );
        }
        if (!"none".equalsIgnoreCase(webApplicationType)
                || webApplicationContext) {
            throw new IllegalStateException(
                    "Local ADMIN provisioning requires non-web mode."
            );
        }
        if (!"never".equalsIgnoreCase(sqlInitMode)) {
            throw new IllegalStateException(
                    "Database initialization must be disabled."
            );
        }
        validateLocalDatabaseUrl(databaseUrl);
    }

    static void validate(Environment environment,
            ConfigurableApplicationContext context) {
        validate(
                environment.getActiveProfiles(),
                environment.getProperty(OPT_IN_PROPERTY),
                environment.getProperty(DATABASE_URL_PROPERTY),
                environment.getProperty(WEB_APPLICATION_TYPE_PROPERTY),
                environment.getProperty(SQL_INIT_MODE_PROPERTY),
                context instanceof WebApplicationContext
        );
    }

    static void validateLocalDatabaseUrl(String databaseUrl) {
        if (databaseUrl == null
                || !ALLOWED_DATABASE_URL.matcher(databaseUrl).matches()) {
            throw new IllegalStateException(
                    "Local ADMIN provisioning requires the approved localhost database."
            );
        }
    }

    static void verifyDataSourceTarget(DataSource dataSource) {
        try (Connection connection = dataSource.getConnection()) {
            validateLocalDatabaseUrl(
                    connection.getMetaData().getURL()
            );
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "The configured local database could not be verified.",
                    exception
            );
        }
    }
}
