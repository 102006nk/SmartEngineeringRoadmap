package com.smartengineering.backend.auth;

import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Locale;
import java.util.Objects;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;

final class LocalAdminAccountProvisioner {

    private static final int MAX_PASSWORD_BYTES = 72;
    private static final int MAX_NAME_LENGTH = 100;
    private static final int MAX_EMAIL_LENGTH = 150;

    private final UserAccountDAO userAccountDAO;
    private final PasswordEncoder passwordEncoder;

    LocalAdminAccountProvisioner(
            UserAccountDAO userAccountDAO,
            PasswordEncoder passwordEncoder) {
        this.userAccountDAO = Objects.requireNonNull(
                userAccountDAO,
                "userAccountDAO"
        );
        this.passwordEncoder = Objects.requireNonNull(
                passwordEncoder,
                "passwordEncoder"
        );
    }

    void createAdmin(String name, String email, char[] password) {
        try {
            String normalizedName = validateName(name);
            String normalizedEmail = normalizeAndValidateEmail(email);
            validatePassword(password);

            boolean emailExists;
            try {
                emailExists = userAccountDAO.existsByEmail(normalizedEmail);
            } catch (RuntimeException exception) {
                throw failure(
                        LocalAdminProvisioningFailure.Category.DATABASE_CHECK
                );
            }
            if (emailExists) {
                throw failure(
                        LocalAdminProvisioningFailure.Category.DUPLICATE_EMAIL
                );
            }

            String passwordHash;
            try {
                passwordHash = passwordEncoder.encode(
                        CharBuffer.wrap(password)
                );
            } catch (RuntimeException exception) {
                throw failure(
                        LocalAdminProvisioningFailure.Category
                                .PASSWORD_PROCESSING
                );
            }
            try {
                userAccountDAO.insertAdmin(
                        normalizedName,
                        normalizedEmail,
                        passwordHash
                );
            } catch (DuplicateKeyException exception) {
                throw failure(
                        LocalAdminProvisioningFailure.Category.DUPLICATE_EMAIL
                );
            } catch (RuntimeException exception) {
                throw failure(
                        LocalAdminProvisioningFailure.Category.DATABASE_WRITE
                );
            }
        } finally {
            if (password != null) {
                Arrays.fill(password, '\0');
            }
        }
    }

    private String validateName(String name) {
        if (name == null) {
            throw failure(
                    LocalAdminProvisioningFailure.Category.INVALID_ACCOUNT_INPUT
            );
        }
        String normalized = name.trim();
        if (normalized.isEmpty() || normalized.length() > MAX_NAME_LENGTH) {
            throw failure(
                    LocalAdminProvisioningFailure.Category.INVALID_ACCOUNT_INPUT
            );
        }
        return normalized;
    }

    private String normalizeAndValidateEmail(String email) {
        if (email == null) {
            throw failure(
                    LocalAdminProvisioningFailure.Category.INVALID_ACCOUNT_INPUT
            );
        }
        String normalized = email.trim().toLowerCase(Locale.ROOT);
        int atIndex = normalized.indexOf('@');
        int domainDot = normalized.lastIndexOf('.');
        if (normalized.isEmpty()
                || normalized.length() > MAX_EMAIL_LENGTH
                || atIndex <= 0
                || atIndex != normalized.lastIndexOf('@')
                || atIndex == normalized.length() - 1
                || domainDot <= atIndex + 1
                || domainDot == normalized.length() - 1
                || normalized.chars().anyMatch(Character::isWhitespace)) {
            throw failure(
                    LocalAdminProvisioningFailure.Category.INVALID_ACCOUNT_INPUT
            );
        }
        return normalized;
    }

    private void validatePassword(char[] password) {
        if (password == null || password.length == 0) {
            throw failure(
                    LocalAdminProvisioningFailure.Category.EMPTY_PASSWORD
            );
        }

        ByteBuffer encoded;
        try {
            encoded = StandardCharsets.UTF_8.newEncoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .encode(CharBuffer.wrap(password));
        } catch (CharacterCodingException exception) {
            throw failure(
                    LocalAdminProvisioningFailure.Category.INVALID_ACCOUNT_INPUT
            );
        }
        try {
            if (encoded.remaining() > MAX_PASSWORD_BYTES) {
                throw failure(
                        LocalAdminProvisioningFailure.Category.INVALID_ACCOUNT_INPUT
                );
            }
        } finally {
            if (encoded.hasArray()) {
                Arrays.fill(encoded.array(), (byte) 0);
            }
        }
    }

    private LocalAdminProvisioningFailure failure(
            LocalAdminProvisioningFailure.Category category) {
        return new LocalAdminProvisioningFailure(category);
    }
}
