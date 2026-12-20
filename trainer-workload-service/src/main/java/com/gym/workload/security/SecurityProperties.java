package com.gym.workload.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.nio.charset.StandardCharsets;

@ConfigurationProperties("workload.security")
public record SecurityProperties(Jwt jwt) {

    public record Jwt(String secret, String issuer, String audience) {

        static final int MIN_SECRET_BYTES = 32;

        public Jwt {
            if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_BYTES) {
                throw new IllegalStateException(
                        "workload.security.jwt.secret must have at least " + MIN_SECRET_BYTES + " bytes for HS256");
            }
            if (issuer == null || issuer.isBlank() || audience == null || audience.isBlank()) {
                throw new IllegalStateException("workload.security.jwt.issuer and audience are required");
            }
        }
    }
}
