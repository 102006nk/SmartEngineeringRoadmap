package com.smartengineering.backend.auth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OAuthTokenEncryptionServiceTest {
    private static final String TEST_KEY =
            "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=";

    @Test
    void encryptsTokensWithUniqueNoncesAndDecryptsThem() {
        OAuthTokenEncryptionService service =
                new OAuthTokenEncryptionService(TEST_KEY);

        String first = service.encrypt("provider-access-token");
        String second = service.encrypt("provider-access-token");

        assertNotEquals(first, second);
        assertEquals("provider-access-token", service.decrypt(first));
        assertEquals("provider-access-token", service.decrypt(second));
    }

    @Test
    void rejectsTamperedTokenAndMissingEncryptionKey() {
        OAuthTokenEncryptionService service =
                new OAuthTokenEncryptionService(TEST_KEY);
        String encrypted = service.encrypt("provider-access-token");
        byte[] payload = java.util.Base64.getDecoder().decode(encrypted);
        payload[payload.length - 1] ^= 1;
        String tampered = java.util.Base64.getEncoder().encodeToString(payload);

        assertThrows(IllegalStateException.class,
                () -> service.decrypt(tampered));
        assertThrows(IllegalStateException.class,
                () -> new OAuthTokenEncryptionService("").encrypt("token"));
    }
}
