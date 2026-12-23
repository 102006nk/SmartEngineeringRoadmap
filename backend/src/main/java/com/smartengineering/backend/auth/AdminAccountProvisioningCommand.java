package com.smartengineering.backend.auth;

import java.io.Console;
import java.util.Arrays;
import java.util.Map;

import javax.sql.DataSource;

import com.smartengineering.adminprovisioning.ProvisioningApplicationConfiguration;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.security.crypto.password.PasswordEncoder;

public final class AdminAccountProvisioningCommand {

    private static final String CONFIRMATION =
            "CREATE ADMIN IN smart_engineering_roadmap";
    private static final String SUCCESS_MESSAGE =
            "Local ADMIN test account created.";
    private static final String FAILURE_MESSAGE =
            "Local ADMIN provisioning failed.";

    private AdminAccountProvisioningCommand() {
    }

    public static void main(String[] args) {
        int exitCode;
        try {
            run(args, requireConsole(System.console()));
            exitCode = 0;
        } catch (LocalAdminProvisioningFailure failure) {
            System.err.printf(
                    "%s Failure category: %s.%n",
                    FAILURE_MESSAGE,
                    failure.category()
            );
            exitCode = 1;
        } catch (Exception exception) {
            System.err.printf(
                    "%s Failure category: %s.%n",
                    FAILURE_MESSAGE,
                    LocalAdminProvisioningFailure.Category
                            .INITIALIZATION_OR_GUARD
            );
            exitCode = 1;
        }
        if (exitCode != 0) {
            System.exit(exitCode);
        }
    }

    static Console requireConsole(Console console) {
        if (console == null) {
            throw new LocalAdminProvisioningFailure(
                    LocalAdminProvisioningFailure.Category
                            .SECURE_INPUT_UNAVAILABLE
            );
        }
        return console;
    }

    private static void run(String[] args, Console console) throws Exception {
        SpringApplication application =
                new SpringApplication(
                        ProvisioningApplicationConfiguration.class
                );
        application.setWebApplicationType(WebApplicationType.NONE);
        application.setDefaultProperties(Map.of(
                "logging.level.root", "OFF",
                "spring.main.banner-mode", "off",
                "spring.sql.init.mode", "never"
        ));
        application.addInitializers(
                new LocalAdminProvisioningInitializer()
        );

        try (ConfigurableApplicationContext context = application.run(args)) {
            LocalAdminProvisioningGuard.verifyDataSourceTarget(
                    context.getBean(DataSource.class)
            );

            if (!CONFIRMATION.equals(console.readLine(
                    "Type %s to continue: ",
                    CONFIRMATION
            ))) {
                throw new IllegalStateException(
                        "Local database confirmation was not provided."
                );
            }

            String name = console.readLine("Admin display name: ");
            String email = console.readLine("Admin email: ");
            char[] password = null;
            try {
                password = ConfirmedPasswordInput.read(
                        SecurePasswordPrompt.forConsole(console)
                );
                new LocalAdminAccountProvisioner(
                        context.getBean(UserAccountDAO.class),
                        context.getBean(PasswordEncoder.class)
                ).createAdmin(name, email, password);
                console.writer().println(SUCCESS_MESSAGE);
                console.writer().flush();
            } finally {
                clear(password);
            }
        }
    }

    private static void clear(char[] value) {
        if (value != null) {
            Arrays.fill(value, '\0');
        }
    }
}
