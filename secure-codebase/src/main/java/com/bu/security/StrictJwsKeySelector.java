/*
 * PA3 secure codebase: Java 17, Spring Boot 3.3.5, Gradle 9.6.0.
 * Agent Contribution Weight: [100%] Agent Generated / [0%] Human Refactored.
 * Human verification: Pending
 */

package com.bu.security;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.KeySourceException;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.JWSKeySelector;
import com.nimbusds.jose.proc.JWSVerificationKeySelector;
import com.nimbusds.jose.proc.SecurityContext;

import java.security.Key;
import java.util.List;

/**
 * C1: selects verification keys only from the configured, trusted key source.
 * <ul>
 *     <li>Only RS256 is allowed; {@code none}, HS256, PS256 and every other algorithm get no key and fail.</li>
 *     <li>A {@code kid} is required and must match a key in the trusted set; an unknown kid gets no key.</li>
 *     <li>Tokens that carry {@code jku}, {@code jwk}, {@code x5u} or {@code x5c} headers are refused outright, so a
 *     token can never point the verifier at an attacker-controlled key.</li>
 * </ul>
 * Returning no keys makes Nimbus reject the token, which Spring reports as 401.
 */
public final class StrictJwsKeySelector implements JWSKeySelector<SecurityContext>
{
    public static final JWSAlgorithm ALLOWED_ALGORITHM = JWSAlgorithm.RS256;

    private final JWSVerificationKeySelector<SecurityContext> delegate;

    public StrictJwsKeySelector( JWKSource<SecurityContext> trustedKeys )
    {
        this.delegate = new JWSVerificationKeySelector<>( ALLOWED_ALGORITHM, trustedKeys );
    }

    @Override
    public List<? extends Key> selectJWSKeys( JWSHeader header, SecurityContext context ) throws KeySourceException
    {
        if ( !ALLOWED_ALGORITHM.equals( header.getAlgorithm() ) )
        {
            return List.of();
        }
        if ( header.getKeyID() == null || header.getKeyID().isBlank() )
        {
            return List.of();
        }
        if ( header.getJWKURL() != null
                || header.getJWK() != null
                || header.getX509CertURL() != null
                || header.getX509CertChain() != null )
        {
            return List.of();
        }
        return delegate.selectJWSKeys( header, context );
    }
}
