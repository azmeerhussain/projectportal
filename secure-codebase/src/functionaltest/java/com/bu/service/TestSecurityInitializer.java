/*
 * PA3 secure codebase: Java 17, Spring Boot 3.3.5, Gradle 9.6.0.
 * Agent Contribution Weight: [100%] Agent Generated / [0%] Human Refactored.
 * Human verification: Pending
 */

package com.bu.service;

import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.MapPropertySource;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;

/**
 * Registered through {@code META-INF/spring.factories} for every functional-test application context. Supplies the
 * secrets the service refuses to start without, generated fresh in memory for this test JVM: the test issuer's
 * public key (from {@link TestTokens}) and a random AES-256 manuscript key. Nothing is written to disk or committed.
 * Added with the lowest precedence so a test can still override them.
 */
public class TestSecurityInitializer implements ApplicationContextInitializer<ConfigurableApplicationContext>
{
    static final String MANUSCRIPT_KEY = randomKey();

    @Override
    public void initialize( ConfigurableApplicationContext context )
    {
        context.getEnvironment().getPropertySources().addLast( new MapPropertySource(
                "functionalTestSecrets",
                Map.of(
                        "JWT_PUBLIC_KEY", TestTokens.publicKeyPem(),
                        "MANUSCRIPT_ENCRYPTION_KEY", MANUSCRIPT_KEY,
                        "RATE_LIMIT_PER_MINUTE", "100000"
                )
        ) );
    }

    private static String randomKey()
    {
        byte[] key = new byte[32];
        new SecureRandom().nextBytes( key );
        return Base64.getEncoder().encodeToString( key );
    }
}
