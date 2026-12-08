package com.smartengineering.backend.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.security.SecureRandom;
import java.util.Base64;

@Service
@org.springframework.context.annotation.Profile("!roadmap")
public class OAuthTokenEncryptionService {
    private static final int NONCE_LENGTH = 12;
    private static final int TAG_LENGTH_BITS = 128;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final String base64Key;

    public OAuthTokenEncryptionService(
            @Value("${oauth.token-encryption-key:${OAUTH_TOKEN_ENCRYPTION_KEY:}}")
            String base64Key) {
        this.base64Key = base64Key;
    }

    public String encrypt(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("OAuth token must not be empty.");
        }
        try {
            byte[] nonce = new byte[NONCE_LENGTH];
            RANDOM.nextBytes(nonce);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(
                    Cipher.ENCRYPT_MODE,
                    new SecretKeySpec(keyBytes(), "AES"),
                    new GCMParameterSpec(TAG_LENGTH_BITS, nonce));
            byte[] ciphertext = cipher.doFinal(
                    value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(
                    ByteBuffer.allocate(nonce.length + ciphertext.length)
                            .put(nonce)
                            .put(ciphertext)
                            .array());
        } catch (java.security.GeneralSecurityException exception) {
            throw new IllegalStateException(
                    "OAuth token encryption failed.", exception);
        }
    }

    public String decrypt(String encryptedValue) {
        if (encryptedValue == null || encryptedValue.isBlank()) {
            throw new IllegalArgumentException(
                    "Encrypted OAuth token must not be empty.");
        }
        try {
            byte[] payload = Base64.getDecoder().decode(encryptedValue);
            if (payload.length <= NONCE_LENGTH) {
                throw new IllegalArgumentException(
                        "Encrypted OAuth token is malformed.");
            }
            ByteBuffer buffer = ByteBuffer.wrap(payload);
            byte[] nonce = new byte[NONCE_LENGTH];
            buffer.get(nonce);
            byte[] ciphertext = new byte[buffer.remaining()];
            buffer.get(ciphertext);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(
                    Cipher.DECRYPT_MODE,
                    new SecretKeySpec(keyBytes(), "AES"),
                    new GCMParameterSpec(TAG_LENGTH_BITS, nonce));
            return new String(
                    cipher.doFinal(ciphertext),
                    java.nio.charset.StandardCharsets.UTF_8);
        } catch (java.security.GeneralSecurityException
                 | IllegalArgumentException exception) {
            throw new IllegalStateException(
                    "OAuth token could not be decrypted.", exception);
        }
    }

    private byte[] keyBytes() {
        if (base64Key == null || base64Key.isBlank()
                || !base64Key.equals(base64Key.trim())) {
            throw new IllegalStateException(
                    "Set OAUTH_TOKEN_ENCRYPTION_KEY to a Base64-encoded 256-bit key.");
        }
        try {
            byte[] key = Base64.getDecoder().decode(base64Key);
            if (key.length != 32) {
                throw new IllegalStateException(
                        "OAUTH_TOKEN_ENCRYPTION_KEY must decode to exactly 32 bytes.");
            }
            return key;
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException(
                    "OAUTH_TOKEN_ENCRYPTION_KEY must be valid Base64.", exception);
        }
    }
}
