/*
 * PA3 secure codebase: Java 17, Spring Boot 3.3.5, Gradle 9.6.0.
 * Agent Contribution Weight: [100%] Agent Generated / [0%] Human Refactored.
 * Human verification: Pending
 */

package com.bu.service;

import com.bu.repository.ProjectRepository;
import com.bu.service.repositoryindexer.api.ArtifactApi.ManuscriptRequest;
import com.bu.service.repositoryindexer.api.ProjectApi.ProjectRequest;
import com.bu.security.ManuscriptCipher;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

import static com.bu.service.FunctionalTestSupport.createProject;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * O5, C6: manuscript file bytes are stored as AES-256-GCM ciphertext and returned decrypted to an allowed caller;
 * the integrity hash is of the original bytes.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ManuscriptEncryptionFunctionalTest
{
    private static final RequestPostProcessor OWNER = TestTokens.as( "encryption-owner", "user" );
    private static final byte[] PLAINTEXT = "Top secret manuscript draft: results section".getBytes( StandardCharsets.UTF_8 );

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private JdbcTemplate jdbc;

    private UUID projectId;
    private UUID manuscriptId;

    @BeforeEach
    void createManuscript() throws Exception
    {
        projectRepository.deleteAll();
        projectId = UUID.fromString( createProject(
                mockMvc,
                objectMapper,
                OWNER,
                new ProjectRequest( "Encrypted project", null, List.of(), null, null, null )
        ).get( "id" ).asText() );
        byte[] response = mockMvc.perform( post( "/api/v1/projects/{p}/artifacts/manuscripts", projectId ).with( OWNER )
                        .contentType( MediaType.APPLICATION_JSON )
                        .content( objectMapper.writeValueAsBytes( new ManuscriptRequest(
                                "Paper", null, null, null, 2026, null ) ) ) )
                .andExpect( status().isCreated() )
                .andReturn().getResponse().getContentAsByteArray();
        manuscriptId = UUID.fromString( objectMapper.readTree( response ).get( "id" ).asText() );
    }

    @Test
    void fileIsStoredEncryptedAndReturnedDecryptedToAllowedCaller() throws Exception
    {
        upload( PLAINTEXT )
                .andExpect( jsonPath( "$.sha256" ).value( sha256( PLAINTEXT ) ) );

        byte[] stored = storedContent();
        assertThat( stored ).isNotEqualTo( PLAINTEXT );
        assertThat( new String( stored, StandardCharsets.ISO_8859_1 ) )
                .doesNotContain( new String( PLAINTEXT, StandardCharsets.ISO_8859_1 ) );
        assertThat( stored ).hasSize( PLAINTEXT.length + ManuscriptCipher.OVERHEAD_BYTES );
        assertThat( jdbc.queryForObject(
                "select sha256 from manuscript_files where artifact_id = ?", String.class, manuscriptId ) )
                .isEqualTo( sha256( PLAINTEXT ) );

        mockMvc.perform( get( "/api/v1/projects/{p}/artifacts/manuscripts/{a}/file", projectId, manuscriptId )
                        .with( OWNER ) )
                .andExpect( status().isOk() )
                .andExpect( content().bytes( PLAINTEXT ) );
    }

    @Test
    void sameContentGetsAFreshNonceEachTime() throws Exception
    {
        upload( PLAINTEXT );
        byte[] first = storedContent();
        upload( PLAINTEXT );
        byte[] second = storedContent();

        assertThat( second ).isNotEqualTo( first );
        assertThat( java.util.Arrays.copyOfRange( second, 1, 1 + ManuscriptCipher.NONCE_BYTES ) )
                .isNotEqualTo( java.util.Arrays.copyOfRange( first, 1, 1 + ManuscriptCipher.NONCE_BYTES ) );
    }

    @Test
    void storedCiphertextIsNotReturnedToCallersWithoutAccess() throws Exception
    {
        upload( PLAINTEXT );

        mockMvc.perform( get( "/api/v1/projects/{p}/artifacts/manuscripts/{a}/file", projectId, manuscriptId )
                        .with( TestTokens.as( "bob", "user" ) ) )
                .andExpect( status().isNotFound() )
                .andExpect( result -> assertThat( result.getResponse().getContentAsByteArray() )
                        .isNotEqualTo( PLAINTEXT ) );
    }

    private org.springframework.test.web.servlet.ResultActions upload( byte[] content ) throws Exception
    {
        return mockMvc.perform( multipart( "/api/v1/projects/{p}/artifacts/manuscripts/{a}/file", projectId, manuscriptId )
                        .file( new MockMultipartFile( "file", "paper.pdf", MediaType.APPLICATION_PDF_VALUE, content ) )
                        .with( OWNER ) )
                .andExpect( status().is2xxSuccessful() );
    }

    private byte[] storedContent()
    {
        return jdbc.queryForObject(
                "select file_content from manuscript_file_contents where artifact_id = ?",
                byte[].class,
                manuscriptId
        );
    }

    private static String sha256( byte[] content ) throws Exception
    {
        return HexFormat.of().formatHex( MessageDigest.getInstance( "SHA-256" ).digest( content ) );
    }
}
