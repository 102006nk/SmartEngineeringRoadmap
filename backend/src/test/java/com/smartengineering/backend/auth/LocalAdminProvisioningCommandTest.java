package com.smartengineering.backend.auth;

import java.io.Console;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Queue;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LocalAdminProvisioningCommandTest {

    @Test
    void abortsWhenSecureConsoleInputIsUnavailable() {
        LocalAdminProvisioningFailure consoleFailure = assertThrows(
                LocalAdminProvisioningFailure.class,
                () -> AdminAccountProvisioningCommand.requireConsole(null)
        );
        assertEquals(
                LocalAdminProvisioningFailure.Category.SECURE_INPUT_UNAVAILABLE,
                consoleFailure.category()
        );

        LocalAdminProvisioningFailure failure = assertThrows(
                LocalAdminProvisioningFailure.class,
                () -> SecurePasswordPrompt.forConsole(null)
        );
        assertEquals(
                LocalAdminProvisioningFailure.Category.SECURE_INPUT_UNAVAILABLE,
                failure.category()
        );
    }

    @Test
    void rejectsEmptyPasswordAndClearsBothBuffers() {
        char[] password = new char[0];
        char[] confirmation = new char[0];
        SecurePasswordPrompt prompt = prompt(password, confirmation);

        LocalAdminProvisioningFailure failure = assertThrows(
                LocalAdminProvisioningFailure.class,
                () -> ConfirmedPasswordInput.read(prompt)
        );

        assertEquals(
                LocalAdminProvisioningFailure.Category.EMPTY_PASSWORD,
                failure.category()
        );
        assertArrayEquals(new char[0], password);
        assertArrayEquals(new char[0], confirmation);
    }

    @Test
    void rejectsMismatchedPasswordAndClearsBothBuffers() {
        char[] password = "first-password".toCharArray();
        char[] confirmation = "different-password".toCharArray();

        LocalAdminProvisioningFailure failure = assertThrows(
                LocalAdminProvisioningFailure.class,
                () -> ConfirmedPasswordInput.read(prompt(password, confirmation))
        );

        assertEquals(
                LocalAdminProvisioningFailure.Category.PASSWORD_MISMATCH,
                failure.category()
        );
        assertArrayEquals(new char[password.length], password);
        assertArrayEquals(new char[confirmation.length], confirmation);
    }

    @Test
    void acceptsMatchingSecureInputAndClearsConfirmationBuffer() {
        char[] entered = "test-password".toCharArray();
        char[] confirmation = "test-password".toCharArray();
        Queue<char[]> inputs = new ArrayDeque<>();
        inputs.add(entered);
        inputs.add(confirmation);
        List<String> prompts = new ArrayList<>();

        char[] password = ConfirmedPasswordInput.read(
                prompt -> {
                    prompts.add(prompt);
                    return inputs.remove();
                }
        );
        try {
            assertArrayEquals("test-password".toCharArray(), password);
            assertEquals(2, prompts.size());
            assertTrue(prompts.get(0).contains("input is hidden"));
            assertTrue(prompts.get(1).contains("input is hidden"));
            assertArrayEquals(
                    new char[confirmation.length],
                    confirmation
            );
        } finally {
            Arrays.fill(password, '\0');
        }
        assertArrayEquals(new char[entered.length], entered);
    }

    private SecurePasswordPrompt prompt(char[] password, char[] confirmation) {
        Queue<char[]> inputs = new ArrayDeque<>();
        inputs.add(password);
        inputs.add(confirmation);
        return message -> inputs.remove();
    }
}
