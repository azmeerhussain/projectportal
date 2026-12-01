/*
 * PA3 secure codebase: Java 17, Spring Boot 3.3.5, Gradle 9.6.0.
 * Agent Contribution Weight: [100%] Agent Generated / [0%] Human Refactored.
 * Human verification: Pending
 */

package com.bu.security;

import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.UUID;

/**
 * C6: AES-256-GCM encryption for manuscript file content.
 * <p>
 * Stored format: {@code [version=1][12-byte random nonce][ciphertext || 16-byte tag]}. A fresh nonce is drawn from
 * {@link SecureRandom} for every value. The artifact id is bound as additional authenticated data, so ciphertext
 * copied onto another record fails to decrypt.
 * <p>
 * C7: construction fails (and so does application startup) when the key is missing or is not exactly 256 bits.
 */
public final class ManuscriptCipher
{
    public static final int NONCE_BYTES = 12;
    public static final int TAG_BITS = 128;
    public static final int OVERHEAD_BYTES = 1 + NONCE_BYTES + TAG_BITS / 8;
    private static final byte FORMAT_VERSION = 1;
    private static final int KEY_BYTES = 32;
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";

    private final SecretKey key;
    private final SecureRandom random = new SecureRandom();

    public ManuscriptCipher( String base64Key )
    {
        if ( base64Key == null || base64Key.isBlank() )
        {
            throw new IllegalStateException( "MANUSCRIPT_ENCRYPTION_KEY is required; refusing to start without it" );
        }
        byte[] raw;
        try
        {
            raw = Base64.getDecoder().decode( base64Key.trim() );
        } catch ( IllegalArgumentException exception )
        {
            throw new IllegalStateException( "MANUSCRIPT_ENCRYPTION_KEY must be base64-encoded" );
        }
        if ( raw.length != KEY_BYTES )
        {
            Arrays.fill( raw, (byte) 0 );
            throw new IllegalStateException( "MANUSCRIPT_ENCRYPTION_KEY must decode to exactly 32 bytes (AES-256)" );
        }
        this.key = new SecretKeySpec( raw, "AES" );
        Arrays.fill( raw, (byte) 0 );
    }

    public byte[] encrypt( byte[] plaintext, UUID recordId )
    {
        byte[] nonce = new byte[NONCE_BYTES];
        random.nextBytes( nonce );
        try
        {
            Cipher cipher = Cipher.getInstance( TRANSFORMATION );
            cipher.init( Cipher.ENCRYPT_MODE, key, new GCMParameterSpec( TAG_BITS, nonce ) );
            cipher.updateAAD( associatedData( recordId ) );
            byte[] ciphertext = cipher.doFinal( plaintext );
            return ByteBuffer.allocate( 1 + NONCE_BYTES + ciphertext.length )
                    .put( FORMAT_VERSION )
                    .put( nonce )
                    .put( ciphertext )
                    .array();
        } catch ( GeneralSecurityException exception )
        {
            throw new IllegalStateException( "Manuscript encryption failed", exception );
        }
    }

    public byte[] decrypt( byte[] stored, UUID recordId )
    {
        if ( stored == null || stored.length < OVERHEAD_BYTES || stored[0] != FORMAT_VERSION )
        {
            throw new IllegalStateException( "Stored manuscript content is not in the expected encrypted format" );
        }
        try
        {
            Cipher cipher = Cipher.getInstance( TRANSFORMATION );
            cipher.init( Cipher.DECRYPT_MODE, key, new GCMParameterSpec( TAG_BITS, stored, 1, NONCE_BYTES ) );
            cipher.updateAAD( associatedData( recordId ) );
            return cipher.doFinal( stored, 1 + NONCE_BYTES, stored.length - 1 - NONCE_BYTES );
        } catch ( AEADBadTagException exception )
        {
            throw new IllegalStateException( "Stored manuscript content failed its integrity check" );
        } catch ( GeneralSecurityException exception )
        {
            throw new IllegalStateException( "Manuscript decryption failed", exception );
        }
    }

    private static byte[] associatedData( UUID recordId )
    {
        return ByteBuffer.allocate( 16 )
                .putLong( recordId.getMostSignificantBits() )
                .putLong( recordId.getLeastSignificantBits() )
                .array();
    }
}
