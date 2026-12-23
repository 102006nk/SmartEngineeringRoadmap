package com.smartengineering.backend.auth;

import java.io.Console;
import java.io.IOError;

@FunctionalInterface
interface SecurePasswordPrompt {

    char[] readPassword(String prompt);

    static SecurePasswordPrompt forConsole(Console console) {
        if (console == null) {
            throw new LocalAdminProvisioningFailure(
                    LocalAdminProvisioningFailure.Category
                            .SECURE_INPUT_UNAVAILABLE
            );
        }
        return prompt -> {
            try {
                return console.readPassword("%s", prompt);
            } catch (IOError error) {
                throw new LocalAdminProvisioningFailure(
                        LocalAdminProvisioningFailure.Category
                                .SECURE_INPUT_UNAVAILABLE
                );
            }
        };
    }
}
