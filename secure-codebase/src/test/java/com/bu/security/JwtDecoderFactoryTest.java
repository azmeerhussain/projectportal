/*
 * PA3 secure codebase: Java 17, Spring Boot 3.3.5, Gradle 9.6.0.
 * Agent Contribution Weight: [100%] Agent Generated / [0%] Human Refactored.
 * Human verification: Pending
 */

package com.bu.security;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtDecoderFactoryTest
{
    @Test
    void refusesToBuildWithoutAVerificationKey()
    {
        assertThatThrownBy( () -> JwtDecoderFactory.create( "", "", "http://localhost:9000", "cs763-api", Duration.ZERO ) )
                .hasMessageContaining( "JWT_JWK_SET_URI or JWT_PUBLIC_KEY" );
    }

    @Test
    void refusesClockSkewAboveSixtySeconds()
    {
        assertThatThrownBy( () -> JwtDecoderFactory.create(
                "http://token-issuer:9000/.well-known/jwks.json", "", "http://localhost:9000", "cs763-api",
                Duration.ofSeconds( 61 ) ) )
                .hasMessageContaining( "clock skew" );
    }

    @Test
    void refusesNonHttpJwksUrlAndBadPublicKey()
    {
        assertThatThrownBy( () -> JwtDecoderFactory.create(
                "file:///etc/jwks.json", "", "http://localhost:9000", "cs763-api", Duration.ZERO ) )
                .hasMessageContaining( "http(s)" );
        assertThatThrownBy( () -> JwtDecoderFactory.create(
                "", "-----BEGIN PUBLIC KEY-----\nAAAA\n-----END PUBLIC KEY-----", "http://localhost:9000", "cs763-api",
                Duration.ZERO ) )
                .hasMessageContaining( "not a valid RSA public key" );
    }

    @Test
    void refusesMissingIssuerOrAudience()
    {
        assertThatThrownBy( () -> JwtDecoderFactory.create(
                "http://token-issuer:9000/.well-known/jwks.json", "", "", "cs763-api", Duration.ZERO ) )
                .hasMessageContaining( "issuer and audience" );
    }
}
