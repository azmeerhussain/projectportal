/*
 * PA3 secure codebase: Java 17, Spring Boot 3.3.5, Gradle 9.6.0.
 * Agent Contribution Weight: [100%] Agent Generated / [0%] Human Refactored.
 * Human verification: Pending
 */

package com.bu.service;

import com.bu.repository.ProjectRepository;
import com.bu.service.repositoryindexer.api.ProjectApi.ProjectRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import static com.bu.service.FunctionalTestSupport.createProject;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * C8: every write endpoint validates bounds, lengths and allowed values and rejects unknown fields. T1: list sizes
 * and request bodies are bounded.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class InputValidationFunctionalTest
{
    private static final RequestPostProcessor OWNER = TestTokens.as( "validation-owner", "user" );

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ProjectRepository projectRepository;

    private UUID projectId;

    @BeforeEach
    void createProjectToWriteInto() throws Exception
    {
        projectRepository.deleteAll();
        projectId = UUID.fromString( createProject(
                mockMvc,
                objectMapper,
                OWNER,
                new ProjectRequest( "Validation project", null, List.of(), null, null, null )
        ).get( "id" ).asText() );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"title\":\"T\",\"owner\":\"bob\"}",
            "{\"title\":\"T\",\"createdBy\":\"bob\"}",
            "{\"title\":\"\"}",
            "{\"title\":\"   \"}",
            "{\"description\":\"no title\"}",
            "{\"title\":\"line\\nbreak\"}",
            "{\"title\":\"T\",\"members\":[{\"memberId\":\"bob\",\"role\":\"student\",\"admin\":true}]}",
            "{\"title\":\"T\",\"members\":[{\"memberId\":\"bad id\",\"role\":\"student\"}]}",
            "{\"title\":\"T\",\"members\":[{\"memberId\":\"\",\"role\":\"student\"}]}",
            "{\"title\":\"T\",\"members\":[null]}",
            "{\"title\":\"T\",\"labIds\":[\"not-a-uuid\"]}",
            "{\"title\":\"T\",\"labIds\":\"x\"}",
            "not json",
            "[]"
    })
    void rejectsInvalidProjectBodies( String body ) throws Exception
    {
        mockMvc.perform( post( "/api/v1/projects" ).with( OWNER ).contentType( MediaType.APPLICATION_JSON ).content( body ) )
                .andExpect( status().isBadRequest() );
        mockMvc.perform( put( "/api/v1/projects/{p}", projectId ).with( OWNER )
                        .contentType( MediaType.APPLICATION_JSON ).content( body ) )
                .andExpect( status().isBadRequest() );
    }

    @Test
    void rejectsOverlongAndOversizedProjectFields() throws Exception
    {
        String longTitle = "x".repeat( 256 );
        mockMvc.perform( post( "/api/v1/projects" ).with( OWNER ).contentType( MediaType.APPLICATION_JSON )
                        .content( "{\"title\":\"" + longTitle + "\"}" ) )
                .andExpect( status().isBadRequest() );

        StringBuilder members = new StringBuilder();
        for ( int i = 0; i < 101; i++ )
        {
            members.append( i == 0 ? "" : "," ).append( "{\"memberId\":\"m" ).append( i ).append( "\",\"role\":\"r\"}" );
        }
        mockMvc.perform( post( "/api/v1/projects" ).with( OWNER ).contentType( MediaType.APPLICATION_JSON )
                        .content( "{\"title\":\"T\",\"members\":[" + members + "]}" ) )
                .andExpect( status().isBadRequest() );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"repoUrl\":\"javascript:alert(1)\"}",
            "{\"repoUrl\":\"ftp://example.com/repo\"}",
            "{\"repoUrl\":\"https://example.com\",\"totalCommitCount\":-1}",
            "{\"repoUrl\":\"https://example.com\",\"latestCommitTimestamp\":-5}",
            "{\"repoUrl\":\"https://example.com\",\"projectId\":\"00000000-0000-0000-0000-000000000000\"}",
            "{\"repoUrl\":\"https://example.com\",\"targetBranch\":\"main\\r\\nINFO forged\"}"
    })
    void rejectsInvalidRepositoryBodies( String body ) throws Exception
    {
        mockMvc.perform( post( "/api/v1/projects/{p}/artifacts/repositories", projectId ).with( OWNER )
                        .contentType( MediaType.APPLICATION_JSON ).content( body ) )
                .andExpect( status().isBadRequest() );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"title\":\"T\",\"year\":99999}",
            "{\"title\":\"T\",\"year\":12}",
            "{\"title\":\"T\",\"authors\":[\"\"]}",
            "{\"title\":\"T\",\"publisher\":{\"name\":\"P\",\"secret\":1}}",
            "{\"title\":\"T\",\"file\":{\"sha256\":\"abc\"}}"
    })
    void rejectsInvalidManuscriptBodies( String body ) throws Exception
    {
        mockMvc.perform( post( "/api/v1/projects/{p}/artifacts/manuscripts", projectId ).with( OWNER )
                        .contentType( MediaType.APPLICATION_JSON ).content( body ) )
                .andExpect( status().isBadRequest() );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"videoUrl\":\"data:text/html,hi\"}",
            "{\"videoUrl\":\"https://v.example.edu\",\"durationMillis\":-1}",
            "{\"videoUrl\":\"https://v.example.edu\",\"durationMillis\":999999999999}",
            "{\"videoUrl\":\"https://v.example.edu\",\"unknown\":1}"
    })
    void rejectsInvalidVideoBodiesOnCreateAndUpdate( String body ) throws Exception
    {
        mockMvc.perform( post( "/api/v1/projects/{p}/artifacts/videos", projectId ).with( OWNER )
                        .contentType( MediaType.APPLICATION_JSON ).content( body ) )
                .andExpect( status().isBadRequest() );

        UUID videoId = UUID.fromString( objectMapper.readTree( mockMvc.perform(
                        post( "/api/v1/projects/{p}/artifacts/videos", projectId ).with( OWNER )
                                .contentType( MediaType.APPLICATION_JSON )
                                .content( "{\"videoUrl\":\"https://v.example.edu\"}" ) )
                .andExpect( status().isCreated() )
                .andReturn().getResponse().getContentAsByteArray() ).get( "id" ).asText() );
        mockMvc.perform( put( "/api/v1/projects/{p}/artifacts/videos/{a}", projectId, videoId ).with( OWNER )
                        .contentType( MediaType.APPLICATION_JSON ).content( body ) )
                .andExpect( status().isBadRequest() );
    }

    @Test
    void rejectsInvalidManuscriptUploads() throws Exception
    {
        UUID manuscriptId = UUID.fromString( objectMapper.readTree( mockMvc.perform(
                        post( "/api/v1/projects/{p}/artifacts/manuscripts", projectId ).with( OWNER )
                                .contentType( MediaType.APPLICATION_JSON )
                                .content( "{\"title\":\"Paper\"}" ) )
                .andExpect( status().isCreated() )
                .andReturn().getResponse().getContentAsByteArray() ).get( "id" ).asText() );
        String path = "/api/v1/projects/{p}/artifacts/manuscripts/{a}/file";
        byte[] bytes = "content".getBytes( StandardCharsets.UTF_8 );

        mockMvc.perform( multipart( path, projectId, manuscriptId )
                        .file( new MockMultipartFile( "file", "run.sh", "application/x-sh", bytes ) )
                        .with( OWNER ) )
                .andExpect( status().isBadRequest() );
        mockMvc.perform( multipart( path, projectId, manuscriptId )
                        .file( new MockMultipartFile( "file", "../../etc/passwd", MediaType.APPLICATION_PDF_VALUE, bytes ) )
                        .with( OWNER ) )
                .andExpect( status().isBadRequest() );
        mockMvc.perform( multipart( path, projectId, manuscriptId )
                        .file( new MockMultipartFile( "file", "a\r\nb.pdf", MediaType.APPLICATION_PDF_VALUE, bytes ) )
                        .with( OWNER ) )
                .andExpect( status().isBadRequest() );
        mockMvc.perform( multipart( path, projectId, manuscriptId )
                        .file( new MockMultipartFile( "file", "empty.pdf", MediaType.APPLICATION_PDF_VALUE, new byte[0] ) )
                        .with( OWNER ) )
                .andExpect( status().isBadRequest() );
        mockMvc.perform( multipart( path, projectId, manuscriptId )
                        .file( new MockMultipartFile( "file", "paper.pdf", MediaType.APPLICATION_PDF_VALUE, bytes ) )
                        .file( new MockMultipartFile( "extra", "x.pdf", MediaType.APPLICATION_PDF_VALUE, bytes ) )
                        .with( OWNER ) )
                .andExpect( status().isBadRequest() );
        mockMvc.perform( multipart( path, projectId, manuscriptId )
                        .file( new MockMultipartFile( "file", "paper.pdf", MediaType.APPLICATION_PDF_VALUE, bytes ) )
                        .param( "owner", "bob" )
                        .with( OWNER ) )
                .andExpect( status().isBadRequest() );
        mockMvc.perform( multipart( path, projectId, manuscriptId ).with( OWNER ) )
                .andExpect( status().isBadRequest() );
    }

    @Test
    void rejectsInvalidQueryParameters() throws Exception
    {
        mockMvc.perform( get( "/api/v1/projects" ).with( OWNER ).param( "artifactType", "secrets" ) )
                .andExpect( status().isBadRequest() );
        mockMvc.perform( get( "/api/v1/projects" ).with( OWNER ).param( "keyword", "x".repeat( 201 ) ) )
                .andExpect( status().isBadRequest() );
        mockMvc.perform( get( "/api/v1/projects" ).with( OWNER ).param( "keyword", "a\nb" ) )
                .andExpect( status().isBadRequest() );
        mockMvc.perform( get( "/api/v1/projects" ).with( OWNER ).param( "labId", "not-a-uuid" ) )
                .andExpect( status().isBadRequest() );
        mockMvc.perform( get( "/api/v1/projects" ).with( OWNER ).param( "size", "101" ) )
                .andExpect( status().isBadRequest() );
        mockMvc.perform( get( "/api/v1/projects" ).with( OWNER ).param( "page", "-1" ) )
                .andExpect( status().isBadRequest() );
        mockMvc.perform( get( "/api/v1/projects/{p}/artifacts", projectId ).with( OWNER ).param( "size", "0" ) )
                .andExpect( status().isBadRequest() );
        mockMvc.perform( get( "/api/v1/projects/{p}", "not-a-uuid" ).with( OWNER ) )
                .andExpect( status().isBadRequest() );
    }

    @Test
    void unknownArtifactTypeInPathIsNotFound() throws Exception
    {
        mockMvc.perform( get( "/api/v1/projects/{p}/artifacts/secrets", projectId ).with( OWNER ) )
                .andExpect( status().isNotFound() );
    }

    @Test
    void rejectsOversizedJsonBody() throws Exception
    {
        String description = "x".repeat( 1_100_000 );
        mockMvc.perform( post( "/api/v1/projects" ).with( OWNER ).contentType( MediaType.APPLICATION_JSON )
                        .content( "{\"title\":\"T\",\"description\":\"" + description + "\"}" ) )
                .andExpect( status().isPayloadTooLarge() );
    }

    @Test
    void pagingBoundsListResults() throws Exception
    {
        for ( int i = 0; i < 3; i++ )
        {
            mockMvc.perform( post( "/api/v1/projects/{p}/artifacts/videos", projectId ).with( OWNER )
                            .contentType( MediaType.APPLICATION_JSON )
                            .content( "{\"videoUrl\":\"https://v.example.edu/" + i + "\"}" ) )
                    .andExpect( status().isCreated() );
        }
        mockMvc.perform( get( "/api/v1/projects/{p}/artifacts", projectId ).with( OWNER ).param( "size", "2" ) )
                .andExpect( status().isOk() )
                .andExpect( jsonPath( "$.length()" ).value( 2 ) );
        mockMvc.perform( get( "/api/v1/projects/{p}/artifacts/videos", projectId ).with( OWNER )
                        .param( "size", "2" ).param( "page", "1" ) )
                .andExpect( status().isOk() )
                .andExpect( jsonPath( "$.length()" ).value( 1 ) );
        mockMvc.perform( get( "/api/v1/projects" ).with( OWNER ).param( "size", "1" ).param( "page", "1" ) )
                .andExpect( status().isOk() )
                .andExpect( jsonPath( "$.length()" ).value( 0 ) );
    }
}
