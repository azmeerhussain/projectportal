/*
 * PA3 secure codebase: Java 17, Spring Boot 3.3.5, Gradle 9.6.0.
 * Agent Contribution Weight: [100%] Agent Generated / [0%] Human Refactored.
 * Human verification: Pending
 */

package com.bu.service;

import com.bu.repository.ProjectRepository;
import com.bu.service.repositoryindexer.api.ArtifactApi.GitRepositoryRequest;
import com.bu.service.repositoryindexer.api.ArtifactApi.ManuscriptRequest;
import com.bu.service.repositoryindexer.api.ProjectApi.MemberRequest;
import com.bu.service.repositoryindexer.api.ProjectApi.ProjectRequest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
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

import static com.bu.service.FunctionalTestSupport.COURSE_ID;
import static com.bu.service.FunctionalTestSupport.createProject;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * O4, C3, C4, C5: a different user's valid token cannot change or download someone else's project, role rules are
 * enforced, and denied record access looks exactly like a missing record (404).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthorizationFunctionalTest
{
    private static final RequestPostProcessor OWNER = TestTokens.as( "owner-sub", "user" );
    private static final RequestPostProcessor OTHER_USER = TestTokens.as( "bob", "user" );
    private static final RequestPostProcessor ADMIN = TestTokens.as( "platform-admin", "admin" );
    private static final RequestPostProcessor LINKED_FACULTY = TestTokens.as( "alice", "faculty_instructor" );
    private static final RequestPostProcessor ALICE_WITHOUT_ROLE = TestTokens.as( "alice", "user" );
    private static final RequestPostProcessor UNLINKED_FACULTY = TestTokens.as( "dave", "faculty_instructor" );
    private static final byte[] FILE = "confidential manuscript".getBytes( StandardCharsets.UTF_8 );

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ProjectRepository projectRepository;

    private UUID projectId;
    private UUID manuscriptId;

    @BeforeEach
    void createOwnedProjectWithManuscriptFile() throws Exception
    {
        projectRepository.deleteAll();
        projectId = UUID.fromString( createProject(
                mockMvc,
                objectMapper,
                OWNER,
                new ProjectRequest(
                        "Owned project",
                        "Belongs to owner-sub",
                        List.of( new MemberRequest( "teammate", "student" ) ),
                        List.of(),
                        List.of(),
                        List.of( COURSE_ID )
                )
        ).get( "id" ).asText() );
        manuscriptId = id( mockMvc.perform( post( "/api/v1/projects/{p}/artifacts/manuscripts", projectId )
                        .with( OWNER )
                        .contentType( MediaType.APPLICATION_JSON )
                        .content( objectMapper.writeValueAsBytes( manuscript( "Private paper" ) ) ) )
                .andExpect( status().isCreated() )
                .andReturn().getResponse().getContentAsByteArray() );
        mockMvc.perform( multipart( "/api/v1/projects/{p}/artifacts/manuscripts/{a}/file", projectId, manuscriptId )
                        .file( new MockMultipartFile( "file", "paper.pdf", MediaType.APPLICATION_PDF_VALUE, FILE ) )
                        .with( OWNER ) )
                .andExpect( status().isCreated() );
    }

    @Test
    void creatorSubIsStoredAsMemberAndCannotBeSpoofedFromBody() throws Exception
    {
        mockMvc.perform( get( "/api/v1/projects/{p}", projectId ).with( OTHER_USER ) )
                .andExpect( status().isOk() )
                .andExpect( jsonPath( "$.members[*].memberId", hasItem( "owner-sub" ) ) );
        assertThat( projectRepository.findById( projectId ).orElseThrow().getCreatedBy() ).isEqualTo( "owner-sub" );

        String spoofed = """
                {"title":"Spoof","members":[],"labIds":[],"departmentIds":[],"courseIds":[],"createdBy":"bob"}
                """;
        mockMvc.perform( post( "/api/v1/projects" ).with( OTHER_USER )
                        .contentType( MediaType.APPLICATION_JSON ).content( spoofed ) )
                .andExpect( status().isBadRequest() );
    }

    @Test
    void otherUserCanReadMetadataAndSearch() throws Exception
    {
        mockMvc.perform( get( "/api/v1/projects/{p}", projectId ).with( OTHER_USER ) ).andExpect( status().isOk() );
        mockMvc.perform( get( "/api/v1/projects/{p}/artifacts", projectId ).with( OTHER_USER ) )
                .andExpect( status().isOk() )
                .andExpect( jsonPath( "$.length()" ).value( 1 ) );
        mockMvc.perform( get( "/api/v1/projects/{p}/artifacts/manuscripts/{a}", projectId, manuscriptId ).with( OTHER_USER ) )
                .andExpect( status().isOk() )
                .andExpect( jsonPath( "$.file.originalFilename" ).value( "paper.pdf" ) );
        mockMvc.perform( get( "/api/v1/projects" ).param( "keyword", "Owned" ).with( OTHER_USER ) )
                .andExpect( status().isOk() )
                .andExpect( jsonPath( "$.length()" ).value( 1 ) );
    }

    @Test
    void otherUserCannotUpdateOrDeleteSomeoneElsesProject() throws Exception
    {
        mockMvc.perform( put( "/api/v1/projects/{p}", projectId ).with( OTHER_USER )
                        .contentType( MediaType.APPLICATION_JSON )
                        .content( objectMapper.writeValueAsBytes( new ProjectRequest(
                                "Hijacked", null, List.of( new MemberRequest( "bob", "owner" ) ), null, null, null ) ) ) )
                .andExpect( status().isNotFound() );
        mockMvc.perform( delete( "/api/v1/projects/{p}", projectId ).with( OTHER_USER ) )
                .andExpect( status().isNotFound() );

        mockMvc.perform( get( "/api/v1/projects/{p}", projectId ).with( OWNER ) )
                .andExpect( status().isOk() )
                .andExpect( jsonPath( "$.title" ).value( "Owned project" ) );
    }

    @Test
    void deniedRecordLooksTheSameAsMissingRecord() throws Exception
    {
        byte[] denied = mockMvc.perform( delete( "/api/v1/projects/{p}", projectId ).with( OTHER_USER ) )
                .andExpect( status().isNotFound() )
                .andReturn().getResponse().getContentAsByteArray();
        byte[] missing = mockMvc.perform( delete( "/api/v1/projects/{p}", UUID.randomUUID() ).with( OTHER_USER ) )
                .andExpect( status().isNotFound() )
                .andReturn().getResponse().getContentAsByteArray();

        JsonNode deniedBody = objectMapper.readTree( denied );
        JsonNode missingBody = objectMapper.readTree( missing );
        assertThat( deniedBody.get( "detail" ) ).isEqualTo( missingBody.get( "detail" ) );
        assertThat( deniedBody.get( "status" ) ).isEqualTo( missingBody.get( "status" ) );
    }

    @Test
    void otherUserCannotChangeSomeoneElsesArtifacts() throws Exception
    {
        mockMvc.perform( post( "/api/v1/projects/{p}/artifacts/repositories", projectId ).with( OTHER_USER )
                        .contentType( MediaType.APPLICATION_JSON )
                        .content( objectMapper.writeValueAsBytes( repository() ) ) )
                .andExpect( status().isNotFound() );
        mockMvc.perform( put( "/api/v1/projects/{p}/artifacts/manuscripts/{a}", projectId, manuscriptId ).with( OTHER_USER )
                        .contentType( MediaType.APPLICATION_JSON )
                        .content( objectMapper.writeValueAsBytes( manuscript( "Hijacked" ) ) ) )
                .andExpect( status().isNotFound() );
        mockMvc.perform( delete( "/api/v1/projects/{p}/artifacts/manuscripts/{a}", projectId, manuscriptId ).with( OTHER_USER ) )
                .andExpect( status().isNotFound() );
        mockMvc.perform( multipart( "/api/v1/projects/{p}/artifacts/manuscripts/{a}/file", projectId, manuscriptId )
                        .file( new MockMultipartFile( "file", "evil.pdf", MediaType.APPLICATION_PDF_VALUE, new byte[]{1} ) )
                        .with( OTHER_USER ) )
                .andExpect( status().isNotFound() );
        mockMvc.perform( delete( "/api/v1/projects/{p}/artifacts/manuscripts/{a}/file", projectId, manuscriptId )
                        .with( OTHER_USER ) )
                .andExpect( status().isNotFound() );

        mockMvc.perform( get( "/api/v1/projects/{p}/artifacts/manuscripts/{a}", projectId, manuscriptId ).with( OWNER ) )
                .andExpect( status().isOk() )
                .andExpect( jsonPath( "$.title" ).value( "Private paper" ) )
                .andExpect( jsonPath( "$.file.originalFilename" ).value( "paper.pdf" ) );
    }

    @Test
    void otherUserCannotDownloadSomeoneElsesManuscriptFiles() throws Exception
    {
        mockMvc.perform( get( "/api/v1/projects/{p}/artifacts/manuscripts/{a}/file", projectId, manuscriptId )
                        .with( OTHER_USER ) )
                .andExpect( status().isNotFound() );
        mockMvc.perform( get( "/api/v1/projects/{p}/artifacts/manuscripts/download", projectId ).with( OTHER_USER ) )
                .andExpect( status().isNotFound() );
    }

    @Test
    void listedMemberAndAdminMayModifyAndDownload() throws Exception
    {
        RequestPostProcessor teammate = TestTokens.as( "teammate", "user" );
        mockMvc.perform( put( "/api/v1/projects/{p}/artifacts/manuscripts/{a}", projectId, manuscriptId ).with( teammate )
                        .contentType( MediaType.APPLICATION_JSON )
                        .content( objectMapper.writeValueAsBytes( manuscript( "Edited by teammate" ) ) ) )
                .andExpect( status().isOk() );
        mockMvc.perform( get( "/api/v1/projects/{p}/artifacts/manuscripts/{a}/file", projectId, manuscriptId ).with( teammate ) )
                .andExpect( status().isOk() )
                .andExpect( content().bytes( FILE ) );
        mockMvc.perform( get( "/api/v1/projects/{p}/artifacts/manuscripts/{a}/file", projectId, manuscriptId ).with( ADMIN ) )
                .andExpect( status().isOk() )
                .andExpect( content().bytes( FILE ) );
        mockMvc.perform( delete( "/api/v1/projects/{p}", projectId ).with( ADMIN ) )
                .andExpect( status().isNoContent() );
    }

    @Test
    void creatorKeepsAccessAfterRemovingThemselvesFromMembers() throws Exception
    {
        mockMvc.perform( put( "/api/v1/projects/{p}", projectId ).with( OWNER )
                        .contentType( MediaType.APPLICATION_JSON )
                        .content( objectMapper.writeValueAsBytes( new ProjectRequest(
                                "Owned project", null, List.of(), null, null, null ) ) ) )
                .andExpect( status().isOk() );
        mockMvc.perform( get( "/api/v1/projects/{p}/artifacts/manuscripts/{a}/file", projectId, manuscriptId ).with( OWNER ) )
                .andExpect( status().isOk() );
    }

    @Test
    void facultyInstructorLinkedToProjectCourseMayDownloadButNotModify() throws Exception
    {
        mockMvc.perform( get( "/api/v1/projects/{p}/artifacts/manuscripts/{a}/file", projectId, manuscriptId )
                        .with( LINKED_FACULTY ) )
                .andExpect( status().isOk() )
                .andExpect( content().bytes( FILE ) );
        mockMvc.perform( get( "/api/v1/projects/{p}/artifacts/manuscripts/download", projectId ).with( LINKED_FACULTY ) )
                .andExpect( status().isOk() );
        mockMvc.perform( delete( "/api/v1/projects/{p}/artifacts/manuscripts/{a}", projectId, manuscriptId )
                        .with( LINKED_FACULTY ) )
                .andExpect( status().isNotFound() );
    }

    @Test
    void facultyRuleNeedsBothTheRoleAndALinkToTheProject() throws Exception
    {
        mockMvc.perform( get( "/api/v1/projects/{p}/artifacts/manuscripts/{a}/file", projectId, manuscriptId )
                        .with( ALICE_WITHOUT_ROLE ) )
                .andExpect( status().isNotFound() );
        mockMvc.perform( get( "/api/v1/projects/{p}/artifacts/manuscripts/{a}/file", projectId, manuscriptId )
                        .with( UNLINKED_FACULTY ) )
                .andExpect( status().isNotFound() );
        mockMvc.perform( get( "/api/v1/projects/{p}/artifacts/manuscripts/download", projectId ).with( UNLINKED_FACULTY ) )
                .andExpect( status().isNotFound() );
    }

    @Test
    void onlyAdminMayPurge() throws Exception
    {
        mockMvc.perform( post( "/api/v1/projects/purge" ).with( OWNER ) ).andExpect( status().isForbidden() );
        mockMvc.perform( post( "/api/v1/projects/purge" ).with( LINKED_FACULTY ) ).andExpect( status().isForbidden() );
        mockMvc.perform( post( "/api/v1/projects/purge" ).with( ADMIN ) ).andExpect( status().isOk() );
    }

    @Test
    void rolesComeOnlyFromTheRolesClaim() throws Exception
    {
        // A "scope" of admin without the admin role in "roles" must not grant admin.
        mockMvc.perform( post( "/api/v1/projects/purge" )
                        .with( TestTokens.bearer( TestTokens.adminScopeWithoutAdminRole( "bob" ) ) ) )
                .andExpect( status().isForbidden() );
    }

    @Test
    void unlistedRoutesAreDenied() throws Exception
    {
        mockMvc.perform( get( "/api/v1/unknown" ).with( ADMIN ) ).andExpect( status().isForbidden() );
        mockMvc.perform( post( "/api/v1/labs" ).with( ADMIN ) ).andExpect( status().isForbidden() );
        mockMvc.perform( put( "/api/v1/projects/{p}/artifacts", projectId ).with( ADMIN ) ).andExpect( status().isForbidden() );
    }

    private UUID id( byte[] response ) throws Exception
    {
        return UUID.fromString( objectMapper.readTree( response ).get( "id" ).asText() );
    }

    private static ManuscriptRequest manuscript( String title )
    {
        return new ManuscriptRequest( title, "Abstract", List.of( "Author" ), List.of( "keyword" ), 2026, null );
    }

    private static GitRepositoryRequest repository()
    {
        return new GitRepositoryRequest( "https://github.com/example/repo", "main", "Java", 1, 1L );
    }
}
