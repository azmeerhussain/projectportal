/*
 * PA3 secure codebase: Java 17, Spring Boot 3.3.5, Gradle 9.6.0.
 * Agent Contribution Weight: [100%] Agent Generated / [0%] Human Refactored.
 * Human verification: Pending
 */

package com.bu.service;

import com.bu.repository.ProjectRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * O3, C1, C2: every case produced by the mock token issuer's {@code negative} command, recreated with a test-only
 * in-memory key pair under the same case names. Accepted tokens reach the API (200); every rejected token gets 401.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TokenValidationFunctionalTest
{
    private static final Map<String, TestTokens.Case> CASES = TestTokens.negativeTokens( "alice", "bob" );

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProjectRepository projectRepository;

    @BeforeEach
    void clearProjects()
    {
        projectRepository.deleteAll();
    }

    static Stream<Arguments> issuerCases()
    {
        return CASES.entrySet().stream().map( entry -> Arguments.of( entry.getKey(), entry.getValue() ) );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("issuerCases")
    void mockIssuerCaseIsAcceptedOrRejectedAsLabelled( String name, TestTokens.Case tokenCase ) throws Exception
    {
        int expected = tokenCase.accept() ? 200 : 401;

        int actual = mockMvc.perform( get( "/api/v1/projects" ).with( TestTokens.bearer( tokenCase.token() ) ) )
                .andReturn().getResponse().getStatus();

        assertThat( actual ).as( name ).isEqualTo( expected );
    }

    @Test
    void issuerCaseSetMatchesTheMockIssuer()
    {
        assertThat( CASES.keySet() ).containsExactlyInAnyOrder(
                "valid", "valid_other_user", "expired", "not_yet_valid", "missing_exp", "wrong_issuer",
                "wrong_audience", "valid_aud_array", "expired_2min", "alg_none", "hs256_key_confusion",
                "bad_signature", "tampered_payload", "unknown_kid", "alg_not_allowed", "jku_injection", "malformed"
        );
    }

    @Test
    void rejectsJkuHeaderEvenWhenSignedByTheTrustedKey() throws Exception
    {
        mockMvc.perform( get( "/api/v1/projects" ).with( TestTokens.bearer( TestTokens.jkuHeaderSignedByIssuer( "alice" ) ) ) )
                .andExpect( status().isUnauthorized() );
    }

    @Test
    void rejectsTokenWithoutKeyId() throws Exception
    {
        mockMvc.perform( get( "/api/v1/projects" ).with( TestTokens.bearer( TestTokens.missingKid( "alice" ) ) ) )
                .andExpect( status().isUnauthorized() );
    }

    @Test
    void rejectedTokensCannotWrite() throws Exception
    {
        for ( String name : new String[]{"expired", "alg_none", "hs256_key_confusion", "tampered_payload", "unknown_kid"} )
        {
            int actual = mockMvc.perform( post( "/api/v1/projects/purge" )
                            .with( TestTokens.bearer( CASES.get( name ).token() ) ) )
                    .andReturn().getResponse().getStatus();
            assertThat( actual ).as( name ).isEqualTo( 401 );
        }
    }

    static Stream<MockHttpServletRequestBuilder> everyRoute()
    {
        UUID id = UUID.randomUUID();
        String artifacts = "/api/v1/projects/" + id + "/artifacts";
        return Stream.of(
                get( "/api/v1/projects" ),
                post( "/api/v1/projects" ),
                get( "/api/v1/projects/" + id ),
                put( "/api/v1/projects/" + id ),
                delete( "/api/v1/projects/" + id ),
                post( "/api/v1/projects/purge" ),
                get( "/api/v1/labs" ),
                get( "/api/v1/departments" ),
                get( "/api/v1/courses" ),
                get( artifacts ),
                get( artifacts + "/manuscripts" ),
                post( artifacts + "/repositories" ),
                post( artifacts + "/manuscripts" ),
                post( artifacts + "/videos" ),
                get( artifacts + "/videos/" + id ),
                put( artifacts + "/videos/" + id ),
                delete( artifacts + "/videos/" + id ),
                post( artifacts + "/manuscripts/" + id + "/file" ),
                get( artifacts + "/manuscripts/" + id + "/file" ),
                delete( artifacts + "/manuscripts/" + id + "/file" ),
                get( artifacts + "/manuscripts/download" ),
                get( "/actuator/health" ),
                get( "/health" ),
                get( "/error" )
        );
    }

    /** C2: no endpoint is public; this service has no health check. */
    @ParameterizedTest
    @MethodSource("everyRoute")
    void everyRouteRequiresAToken( MockHttpServletRequestBuilder request ) throws Exception
    {
        mockMvc.perform( request ).andExpect( status().isUnauthorized() );
    }

    @Test
    void rejectsNonBearerCredentials() throws Exception
    {
        mockMvc.perform( get( "/api/v1/projects" ).header( HttpHeaders.AUTHORIZATION, "Basic YWxpY2U6c2VjcmV0" ) )
                .andExpect( status().isUnauthorized() );
        mockMvc.perform( get( "/api/v1/projects" ).header( HttpHeaders.AUTHORIZATION, "Bearer" ) )
                .andExpect( status().isUnauthorized() );
        mockMvc.perform( get( "/api/v1/projects" ).param( "access_token", TestTokens.token( "alice" ) ) )
                .andExpect( status().isUnauthorized() );
    }
}
