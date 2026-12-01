/*
 * PA3 secure codebase: Java 17, Spring Boot 3.3.5, Gradle 9.6.0.
 * Agent Contribution Weight: [100%] Agent Generated / [0%] Human Refactored.
 * Human verification: Pending
 */

package com.bu.service;

import com.bu.security.JwtDecoderFactory;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Test-only token minting. The RSA key pair is generated in memory for each test JVM and never written to disk, and
 * tokens are minted at run time, so no private key or token is committed (O3). Token shapes and case names mirror
 * the CS763 mock token issuer v1.0.0 ({@code mock_issuer.py negative}).
 */
public final class TestTokens
{
    public static final String ISSUER = "http://localhost:9000";
    public static final String AUDIENCE = "cs763-api";

    private static final KeyPair ISSUER_KEYS = generateRsa();
    private static final KeyPair ATTACKER_KEYS = generateRsa();
    private static final String KID = JwtDecoderFactory.publicJwk( (RSAPublicKey) ISSUER_KEYS.getPublic() ).getKeyID();
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final Base64.Encoder B64URL = Base64.getUrlEncoder().withoutPadding();

    private TestTokens()
    {
    }

    /** PEM of the test issuer's public key, handed to the app as JWT_PUBLIC_KEY. */
    public static String publicKeyPem()
    {
        return "-----BEGIN PUBLIC KEY-----\n"
                + Base64.getMimeEncoder( 64, "\n".getBytes( StandardCharsets.US_ASCII ) )
                .encodeToString( ISSUER_KEYS.getPublic().getEncoded() )
                + "\n-----END PUBLIC KEY-----\n";
    }

    public static String token( String sub, String... roles )
    {
        return rs256( header(), claims( sub, List.of( roles ) ), ISSUER_KEYS.getPrivate() );
    }

    /** Sends a valid bearer token for {@code sub} with the given roles. */
    public static RequestPostProcessor as( String sub, String... roles )
    {
        return bearer( token( sub, roles ) );
    }

    public static RequestPostProcessor bearer( String token )
    {
        return request -> {
            request.addHeader( HttpHeaders.AUTHORIZATION, "Bearer " + token );
            return request;
        };
    }

    /**
     * The mock issuer's labelled cases. {@code true} means the service should accept the token.
     */
    public static Map<String, Case> negativeTokens( String sub, String otherSub )
    {
        long now = Instant.now().getEpochSecond();
        List<String> roles = List.of( "user" );
        Map<String, Object> hdr = header();
        Map<String, Case> out = new LinkedHashMap<>();

        out.put( "valid", new Case( true, rs256( hdr, claims( sub, roles ), ISSUER_KEYS.getPrivate() ) ) );
        out.put( "valid_other_user", new Case( true, rs256( hdr, claims( otherSub, roles ), ISSUER_KEYS.getPrivate() ) ) );
        out.put( "expired", new Case( false, rs256( hdr, with( claims( sub, roles ),
                "iat", now - 7200, "nbf", now - 7200, "exp", now - 3600 ), ISSUER_KEYS.getPrivate() ) ) );
        out.put( "not_yet_valid", new Case( false, rs256( hdr, with( claims( sub, roles ),
                "nbf", now + 3600 ), ISSUER_KEYS.getPrivate() ) ) );
        Map<String, Object> noExp = claims( sub, roles );
        noExp.remove( "exp" );
        out.put( "missing_exp", new Case( false, rs256( hdr, noExp, ISSUER_KEYS.getPrivate() ) ) );
        out.put( "wrong_issuer", new Case( false, rs256( hdr, with( claims( sub, roles ),
                "iss", "https://evil.example.com" ), ISSUER_KEYS.getPrivate() ) ) );
        out.put( "wrong_audience", new Case( false, rs256( hdr, with( claims( sub, roles ),
                "aud", "some-other-api" ), ISSUER_KEYS.getPrivate() ) ) );
        out.put( "valid_aud_array", new Case( true, rs256( hdr, with( claims( sub, roles ),
                "aud", List.of( AUDIENCE, "some-other-api" ) ), ISSUER_KEYS.getPrivate() ) ) );
        out.put( "expired_2min", new Case( false, rs256( hdr, with( claims( sub, roles ),
                "iat", now - 300, "nbf", now - 300, "exp", now - 120 ), ISSUER_KEYS.getPrivate() ) ) );

        Map<String, Object> noneHeader = with( header(), "alg", "none" );
        out.put( "alg_none", new Case( false, encode( noneHeader ) + "." + encode( claims( sub, roles ) ) + "." ) );

        Map<String, Object> hsHeader = with( header(), "alg", "HS256" );
        String hsInput = encode( hsHeader ) + "." + encode( claims( sub, roles ) );
        out.put( "hs256_key_confusion", new Case( false, hsInput + "." + hmacWithPublicKeyPem( hsInput ) ) );

        out.put( "bad_signature", new Case( false, rs256( hdr, claims( sub, roles ), ATTACKER_KEYS.getPrivate() ) ) );

        String[] valid = rs256( hdr, claims( sub, roles ), ISSUER_KEYS.getPrivate() ).split( "\\." );
        String tamperedPayload = encode( with( claims( otherSub, List.of( "admin" ) ), "scope", "admin" ) );
        out.put( "tampered_payload", new Case( false, valid[0] + "." + tamperedPayload + "." + valid[2] ) );

        out.put( "unknown_kid", new Case( false, rs256( with( header(), "kid", "unknown-key-id" ),
                claims( sub, roles ), ISSUER_KEYS.getPrivate() ) ) );
        out.put( "alg_not_allowed", new Case( false, rs256( with( header(), "alg", "PS256" ),
                claims( sub, roles ), ISSUER_KEYS.getPrivate() ) ) );
        out.put( "jku_injection", new Case( false, rs256( with( header(), "jku", "https://evil.example.com/jwks.json" ),
                claims( sub, roles ), ATTACKER_KEYS.getPrivate() ) ) );
        out.put( "malformed", new Case( false, "not.a.jwt" ) );
        return out;
    }

    /** Extra hardening case: the issuer's own key, but the token asks the verifier to trust a key URL. */
    public static String jkuHeaderSignedByIssuer( String sub )
    {
        return rs256( with( header(), "jku", "https://evil.example.com/jwks.json" ),
                claims( sub, List.of( "user" ) ), ISSUER_KEYS.getPrivate() );
    }

    /** Valid token whose {@code scope} says admin while its {@code roles} claim does not. */
    public static String adminScopeWithoutAdminRole( String sub )
    {
        return rs256( header(), with( claims( sub, List.of( "user" ) ), "scope", "admin" ), ISSUER_KEYS.getPrivate() );
    }

    /** Extra hardening case: correctly signed but without a kid, so no trusted key can be identified. */
    public static String missingKid( String sub )
    {
        Map<String, Object> header = header();
        header.remove( "kid" );
        return rs256( header, claims( sub, List.of( "user" ) ), ISSUER_KEYS.getPrivate() );
    }

    private static Map<String, Object> header()
    {
        Map<String, Object> header = new LinkedHashMap<>();
        header.put( "alg", "RS256" );
        header.put( "typ", "JWT" );
        header.put( "kid", KID );
        return header;
    }

    private static Map<String, Object> claims( String sub, List<String> roles )
    {
        long now = Instant.now().getEpochSecond();
        Map<String, Object> claims = new LinkedHashMap<>();
        claims.put( "iss", ISSUER );
        claims.put( "sub", sub );
        claims.put( "aud", AUDIENCE );
        claims.put( "iat", now );
        claims.put( "nbf", now );
        claims.put( "exp", now + 3600 );
        claims.put( "jti", UUID.randomUUID().toString() );
        if ( !roles.isEmpty() )
        {
            claims.put( "roles", roles );
            claims.put( "scope", String.join( " ", roles ) );
        }
        return claims;
    }

    private static Map<String, Object> with( Map<String, Object> base, Object... pairs )
    {
        Map<String, Object> copy = new LinkedHashMap<>( base );
        for ( int i = 0; i < pairs.length; i += 2 )
        {
            copy.put( (String) pairs[i], pairs[i + 1] );
        }
        return copy;
    }

    /** Signs with RSASSA-PKCS1-v1_5/SHA-256 whatever the header claims (as the mock issuer does for PS256). */
    private static String rs256( Map<String, Object> header, Map<String, Object> claims, PrivateKey key )
    {
        String signingInput = encode( header ) + "." + encode( claims );
        try
        {
            Signature signature = Signature.getInstance( "SHA256withRSA" );
            signature.initSign( key );
            signature.update( signingInput.getBytes( StandardCharsets.US_ASCII ) );
            return signingInput + "." + B64URL.encodeToString( signature.sign() );
        } catch ( Exception exception )
        {
            throw new IllegalStateException( exception );
        }
    }

    private static String hmacWithPublicKeyPem( String signingInput )
    {
        try
        {
            Mac mac = Mac.getInstance( "HmacSHA256" );
            mac.init( new SecretKeySpec( publicKeyPem().getBytes( StandardCharsets.US_ASCII ), "HmacSHA256" ) );
            return B64URL.encodeToString( mac.doFinal( signingInput.getBytes( StandardCharsets.US_ASCII ) ) );
        } catch ( Exception exception )
        {
            throw new IllegalStateException( exception );
        }
    }

    private static String encode( Map<String, Object> json )
    {
        try
        {
            return B64URL.encodeToString( JSON.writeValueAsBytes( json ) );
        } catch ( Exception exception )
        {
            throw new IllegalStateException( exception );
        }
    }

    private static KeyPair generateRsa()
    {
        try
        {
            KeyPairGenerator generator = KeyPairGenerator.getInstance( "RSA" );
            generator.initialize( 2048 );
            return generator.generateKeyPair();
        } catch ( Exception exception )
        {
            throw new IllegalStateException( exception );
        }
    }

    public record Case( boolean accept, String token )
    {
    }
}
