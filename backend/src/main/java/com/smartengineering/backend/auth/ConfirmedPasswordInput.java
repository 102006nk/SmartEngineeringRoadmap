package com.smartengineering.backend.auth;

import java.util.Arrays;
import java.util.Objects;

final class ConfirmedPasswordInput {

    private static final String PASSWORD_PROMPT =
            "Admin password (input is hidden; type it, then press Enter): ";
    private static final String CONFIRMATION_PROMPT =
            "Confirm admin password (input is hidden; type it, then press Enter): ";

    private ConfirmedPasswordInput() {
    }

    static char[] read(SecurePasswordPrompt prompt) {
        Objects.requireNonNull(prompt, "prompt");
        char[] password = null;
        char[] confirmation = null;
        try {
            password = prompt.readPassword(PASSWORD_PROMPT);
            if (password == null) {
                throw unavailable();
            }
            confirmation = prompt.readPassword(CONFIRMATION_PROMPT);
            if (confirmation == null) {
                throw unavailable();
            }
            if (password.length == 0 || confirmation.length == 0) {
                throw new LocalAdminProvisioningFailure(
                        LocalAdminProvisioningFailure.Category.EMPTY_PASSWORD
                );
            }
            if (!Arrays.equals(password, confirmation)) {
                throw new LocalAdminProvisioningFailure(
                        LocalAdminProvisioningFailure.Category
                                .PASSWORD_MISMATCH
                );
            }
            char[] result = password;
            password = null;
            return result;
        } finally {
            clear(password);
            clear(confirmation);
        }
    }

    private static LocalAdminProvisioningFailure unavailable() {
        return new LocalAdminProvisioningFailure(
                LocalAdminProvisioningFailure.Category.SECURE_INPUT_UNAVAILABLE
        );
    }

    private static void clear(char[] value) {
        if (value != null) {
            Arrays.fill(value, '\0');
        }
    }
}
