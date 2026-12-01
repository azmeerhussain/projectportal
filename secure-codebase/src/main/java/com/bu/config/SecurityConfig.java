/*
 * PA3 secure codebase: Java 17, Spring Boot 3.3.5, Gradle 9.6.0.
 * Agent Contribution Weight: [100%] Agent Generated / [0%] Human Refactored.
 * Human verification: Pending
 */

package com.bu.config;

import com.bu.security.Caller;
import com.bu.security.JwtDecoderFactory;
import com.bu.security.ManuscriptCipher;
import com.bu.security.RateLimitFilter;
import com.bu.security.RequestBodyLimitFilter;
import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;

import java.time.Clock;
import java.time.Duration;

/**
 * C1, C2 and C4: every request needs a valid RS256 bearer token from the configured issuer, and each route is listed
 * explicitly with the role it needs. Anything not listed is denied. There are no public endpoints (this service has
 * no health check).
 */
@Configuration
public class SecurityConfig
{
    private static final String PROJECTS = "/api/v1/projects";
    private static final String PROJECT = PROJECTS + "/*";
    private static final String ARTIFACTS = PROJECT + "/artifacts";

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtDecoder jwtDecoder,
            @Value("${app.rate-limit.requests-per-minute}") int requestsPerMinute,
            @Value("${app.request.max-body-bytes}") long maxBodyBytes
    ) throws Exception
    {
        http
                .csrf( AbstractHttpConfigurer::disable )
                .httpBasic( AbstractHttpConfigurer::disable )
                .formLogin( AbstractHttpConfigurer::disable )
                .logout( AbstractHttpConfigurer::disable )
                .requestCache( AbstractHttpConfigurer::disable )
                .sessionManagement( session -> session.sessionCreationPolicy( SessionCreationPolicy.STATELESS ) )
                .headers( headers -> headers
                        .contentSecurityPolicy( csp -> csp.policyDirectives( "default-src 'none'; frame-ancestors 'none'" ) )
                        .referrerPolicy( referrer -> referrer.policy( ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER ) ) )
                .authorizeHttpRequests( auth -> auth
                        // Error dispatches only render the status already chosen for an authorised request.
                        .dispatcherTypeMatchers( DispatcherType.ERROR ).permitAll()
                        // C4: only admin may purge.
                        .requestMatchers( HttpMethod.POST, PROJECTS + "/purge" ).hasRole( Caller.ROLE_ADMIN )
                        // C4: any authenticated caller may read reference data, project profiles, artifact metadata
                        // and search. Downloads are authenticated here and row-checked in ArtifactService.
                        .requestMatchers( HttpMethod.GET,
                                "/api/v1/labs", "/api/v1/departments", "/api/v1/courses",
                                PROJECTS, PROJECT,
                                ARTIFACTS, ARTIFACTS + "/*", ARTIFACTS + "/*/*",
                                ARTIFACTS + "/manuscripts/*/file"
                        ).authenticated()
                        // C4: any authenticated caller may create a project (and becomes its owner/member).
                        // Artifact and project writes are row-checked (members/admin) in the feature services.
                        .requestMatchers( HttpMethod.POST,
                                PROJECTS,
                                ARTIFACTS + "/repositories", ARTIFACTS + "/manuscripts", ARTIFACTS + "/videos",
                                ARTIFACTS + "/manuscripts/*/file"
                        ).authenticated()
                        .requestMatchers( HttpMethod.PUT, PROJECT, ARTIFACTS + "/*/*" ).authenticated()
                        .requestMatchers( HttpMethod.DELETE,
                                PROJECT, ARTIFACTS + "/*/*", ARTIFACTS + "/manuscripts/*/file"
                        ).authenticated()
                        // C4: deny anything that is not explicitly allowed.
                        .anyRequest().denyAll() )
                // C1/C2: bearer JWT only; missing, expired or invalid tokens get 401.
                .oauth2ResourceServer( oauth -> oauth.jwt( jwt -> jwt
                        .decoder( jwtDecoder )
                        .jwtAuthenticationConverter( jwtAuthenticationConverter() ) ) )
                // T1: request budget per caller and body-size cap, applied after the token is authenticated.
                .addFilterAfter(
                        new RateLimitFilter( requestsPerMinute, Clock.systemUTC() ),
                        BearerTokenAuthenticationFilter.class )
                .addFilterAfter( new RequestBodyLimitFilter( maxBodyBytes ), RateLimitFilter.class );
        return http.build();
    }

    /** C1: the only JWT decoder. */
    @Bean
    JwtDecoder jwtDecoder(
            @Value("${app.jwt.jwk-set-uri}") String jwkSetUri,
            @Value("${app.jwt.public-key}") String publicKeyPem,
            @Value("${app.jwt.issuer}") String issuer,
            @Value("${app.jwt.audience}") String audience,
            @Value("${app.jwt.clock-skew-seconds}") long clockSkewSeconds
    )
    {
        return JwtDecoderFactory.create( jwkSetUri, publicKeyPem, issuer, audience, Duration.ofSeconds( clockSkewSeconds ) );
    }

    /** C3: roles come only from the token's {@code roles} claim (mapped to {@code ROLE_<role>}); sub is the principal. */
    static JwtAuthenticationConverter jwtAuthenticationConverter()
    {
        JwtGrantedAuthoritiesConverter roles = new JwtGrantedAuthoritiesConverter();
        roles.setAuthoritiesClaimName( "roles" );
        roles.setAuthorityPrefix( "ROLE_" );
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter( roles );
        converter.setPrincipalClaimName( "sub" );
        return converter;
    }

    /** C6/C7: fails startup when MANUSCRIPT_ENCRYPTION_KEY is missing or not a 256-bit key. */
    @Bean
    ManuscriptCipher manuscriptCipher( @Value("${app.encryption.manuscript-key}") String base64Key )
    {
        return new ManuscriptCipher( base64Key );
    }
}
