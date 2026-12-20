package com.gym.workload.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SecurityPropertiesTest {

    private static final String VALID_SECRET = "a-secret-with-at-least-thirty-two-bytes";

    @Test
    void validJwtSettingsShouldBeAccepted() {
        assertDoesNotThrow(() -> new SecurityProperties.Jwt(VALID_SECRET, "gym-crm", "trainer-workload-service"));
    }

    @Test
    void shortOrMissingSecretShouldBeRejected() {
        assertThrows(IllegalStateException.class,
                () -> new SecurityProperties.Jwt("short", "gym-crm", "trainer-workload-service"));
        assertThrows(IllegalStateException.class,
                () -> new SecurityProperties.Jwt(null, "gym-crm", "trainer-workload-service"));
    }

    @Test
    void missingIssuerOrAudienceShouldBeRejected() {
        assertThrows(IllegalStateException.class,
                () -> new SecurityProperties.Jwt(VALID_SECRET, " ", "trainer-workload-service"));
        assertThrows(IllegalStateException.class, () -> new SecurityProperties.Jwt(VALID_SECRET, "gym-crm", null));
    }
}
