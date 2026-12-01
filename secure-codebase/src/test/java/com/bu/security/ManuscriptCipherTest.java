/*
 * PA3 secure codebase: Java 17, Spring Boot 3.3.5, Gradle 9.6.0.
 * Agent Contribution Weight: [100%] Agent Generated / [0%] Human Refactored.
 * Human verification: Pending
 */

package com.bu.security;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ManuscriptCipherTest
{
    private static final byte[] PLAINTEXT = "manuscript bytes".getBytes( StandardCharsets.UTF_8 );

    private final ManuscriptCipher cipher = new ManuscriptCipher( randomKey() );

    @Test
    void roundTripsAndHidesPlaintext()
    {
        UUID id = UUID.randomUUID();
        byte[] stored = cipher.encrypt( PLAINTEXT, id );

        assertThat( stored ).hasSize( PLAINTEXT.length + ManuscriptCipher.OVERHEAD_BYTES );
        assertThat( new String( stored, StandardCharsets.ISO_8859_1 ) ).doesNotContain( "manuscript" );
        assertThat( cipher.decrypt( stored, id ) ).isEqualTo( PLAINTEXT );
    }

    @Test
    void usesAFreshNonceForEveryValue()
    {
        UUID id = UUID.randomUUID();
        assertThat( cipher.encrypt( PLAINTEXT, id ) ).isNotEqualTo( cipher.encrypt( PLAINTEXT, id ) );
    }

    @Test
    void detectsTamperingAndRecordSwaps()
    {
        UUID id = UUID.randomUUID();
        byte[] stored = cipher.encrypt( PLAINTEXT, id );
        byte[] tampered = stored.clone();
        tampered[tampered.length - 1] ^= 1;

        assertThatThrownBy( () -> cipher.decrypt( tampered, id ) ).isInstanceOf( IllegalStateException.class );
        assertThatThrownBy( () -> cipher.decrypt( stored, UUID.randomUUID() ) ).isInstanceOf( IllegalStateException.class );
        assertThatThrownBy( () -> new ManuscriptCipher( randomKey() ).decrypt( stored, id ) )
                .isInstanceOf( IllegalStateException.class );
        assertThatThrownBy( () -> cipher.decrypt( PLAINTEXT, id ) ).isInstanceOf( IllegalStateException.class );
    }

    @Test
    void refusesMissingOrWrongSizedKeys()
    {
        assertThatThrownBy( () -> new ManuscriptCipher( null ) ).hasMessageContaining( "required" );
        assertThatThrownBy( () -> new ManuscriptCipher( " " ) ).hasMessageContaining( "required" );
        assertThatThrownBy( () -> new ManuscriptCipher( "not base64!" ) ).hasMessageContaining( "base64" );
        assertThatThrownBy( () -> new ManuscriptCipher( Base64.getEncoder().encodeToString( new byte[16] ) ) )
                .hasMessageContaining( "32 bytes" );
    }

    private static String randomKey()
    {
        byte[] key = new byte[32];
        new SecureRandom().nextBytes( key );
        return Base64.getEncoder().encodeToString( key );
    }
}
