/*
 * PA3 secure codebase: Java 17, Spring Boot 3.3.5, Gradle 9.6.0.
 * Agent Contribution Weight: [100%] Agent Generated / [0%] Human Refactored.
 * Human verification: Pending
 */

package com.bu.security;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.KeyUse;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.jwk.source.JWKSourceBuilder;
import com.nimbusds.jose.proc.SecurityContext;
import com.nimbusds.jose.util.DefaultResourceRetriever;
import com.nimbusds.jwt.proc.DefaultJWTProcessor;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.security.KeyFactory;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Collection;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * C1: builds the only {@link JwtDecoder} the service uses.
 */
public final class JwtDecoderFactory
{
    public static final Duration MAX_CLOCK_SKEW = Duration.ofSeconds( 60 );
    private static final int JWKS_TIMEOUT_MILLIS = 2_000;
    private static final int JWKS_SIZE_LIMIT_BYTES = 64 * 1024;
    private static final int MAX_SUBJECT_LENGTH = 255;
    private static final Pattern CONTROL_CHARACTERS = Pattern.compile( "[\\p{Cntrl}\\u0085\\u2028\\u2029]" );

    private JwtDecoderFactory()
    {
    }

    /**
     * @param jwkSetUri  the issuer's JWKS URL (preferred when set)
     * @param publicKeyPem the issuer's RSA public key in PEM form, used when no JWKS URL is configured
     */
    public static JwtDecoder create(
            String jwkSetUri,
            String publicKeyPem,
            String issuer,
            String audience,
            Duration clockSkew
    )
    {
        if ( isBlank( issuer ) || isBlank( audience ) )
        {
            throw new IllegalStateException( "JWT issuer and audience must be configured" );
        }
        if ( clockSkew.isNegative() || clockSkew.compareTo( MAX_CLOCK_SKEW ) > 0 )
        {
            throw new IllegalStateException( "JWT clock skew must be between 0 and 60 seconds" );
        }

        DefaultJWTProcessor<SecurityContext> processor = new DefaultJWTProcessor<>();
        processor.setJWSKeySelector( new StrictJwsKeySelector( trustedKeys( jwkSetUri, publicKeyPem ) ) );
        // Claims are checked once, by the Spring validators below.
        processor.setJWTClaimsSetVerifier( ( claims, context ) -> {
        } );

        NimbusJwtDecoder decoder = new NimbusJwtDecoder( processor );
        decoder.setJwtValidator( validator( issuer, audience, clockSkew ) );
        return decoder;
    }

    static OAuth2TokenValidator<Jwt> validator( String issuer, String audience, Duration clockSkew )
    {
        OAuth2TokenValidator<Jwt> expRequired = new JwtClaimValidator<Instant>( JwtClaimNames.EXP, Objects::nonNull );
        OAuth2TokenValidator<Jwt> audienceMatches = new JwtClaimValidator<Object>(
                JwtClaimNames.AUD,
                aud -> aud instanceof Collection<?> values ? values.contains( audience ) : audience.equals( aud )
        );
        OAuth2TokenValidator<Jwt> subjectRequired = new JwtClaimValidator<Object>(
                JwtClaimNames.SUB,
                sub -> sub instanceof String value
                        && !value.isBlank()
                        && value.length() <= MAX_SUBJECT_LENGTH
                        && !CONTROL_CHARACTERS.matcher( value ).find()
        );
        return new DelegatingOAuth2TokenValidator<>(
                expRequired,
                new JwtTimestampValidator( clockSkew ),
                new JwtIssuerValidator( issuer ),
                audienceMatches,
                subjectRequired
        );
    }

    private static JWKSource<SecurityContext> trustedKeys( String jwkSetUri, String publicKeyPem )
    {
        if ( !isBlank( jwkSetUri ) )
        {
            return JWKSourceBuilder.create(
                    jwksUrl( jwkSetUri ),
                    new DefaultResourceRetriever( JWKS_TIMEOUT_MILLIS, JWKS_TIMEOUT_MILLIS, JWKS_SIZE_LIMIT_BYTES )
            ).build();
        }
        if ( !isBlank( publicKeyPem ) )
        {
            return new ImmutableJWKSet<>( new JWKSet( publicJwk( parseRsaPublicKey( publicKeyPem ) ) ) );
        }
        throw new IllegalStateException( "Set JWT_JWK_SET_URI or JWT_PUBLIC_KEY to the token issuer's public key" );
    }

    /**
     * Wraps a bare public key as a JWK whose kid is its RFC 7638 thumbprint (the mock issuer's kid scheme), so a
     * token naming any other kid is still rejected.
     */
    public static RSAKey publicJwk( RSAPublicKey publicKey )
    {
        try
        {
            return new RSAKey.Builder( publicKey )
                    .keyUse( KeyUse.SIGNATURE )
                    .algorithm( JWSAlgorithm.RS256 )
                    .keyIDFromThumbprint()
                    .build();
        } catch ( JOSEException exception )
        {
            throw new IllegalStateException( "Unable to compute the public key thumbprint", exception );
        }
    }

    static RSAPublicKey parseRsaPublicKey( String pem )
    {
        try
        {
            String base64 = pem
                    .replace( "-----BEGIN PUBLIC KEY-----", "" )
                    .replace( "-----END PUBLIC KEY-----", "" )
                    .replaceAll( "\\s", "" );
            byte[] der = Base64.getDecoder().decode( base64 );
            return (RSAPublicKey) KeyFactory.getInstance( "RSA" ).generatePublic( new X509EncodedKeySpec( der ) );
        } catch ( Exception exception )
        {
            throw new IllegalStateException( "JWT_PUBLIC_KEY is not a valid RSA public key in PEM format" );
        }
    }

    private static URL jwksUrl( String jwkSetUri )
    {
        try
        {
            URI uri = URI.create( jwkSetUri );
            if ( !"http".equals( uri.getScheme() ) && !"https".equals( uri.getScheme() ) )
            {
                throw new IllegalStateException( "JWT_JWK_SET_URI must be an http(s) URL" );
            }
            return uri.toURL();
        } catch ( IllegalArgumentException | MalformedURLException exception )
        {
            throw new IllegalStateException( "JWT_JWK_SET_URI is not a valid URL" );
        }
    }

    private static boolean isBlank( String value )
    {
        return value == null || value.isBlank();
    }
}
