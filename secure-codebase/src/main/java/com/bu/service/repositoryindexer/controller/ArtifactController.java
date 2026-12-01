/*
 * PA3 secure codebase (from A2 functional baseline): Java 17, Spring Boot 3.3.5, Gradle 9.6.0.
 * Agent Contribution Weight: [100%] Agent Generated / [0%] Human Refactored.
 * Human verification: Pending
 */

package com.bu.service.repositoryindexer.controller;

import com.bu.security.Caller;
import com.bu.service.repositoryindexer.api.ArtifactApi.ArtifactResponse;
import com.bu.service.repositoryindexer.api.ArtifactApi.FileMetadataResponse;
import com.bu.service.repositoryindexer.api.ArtifactApi.GitRepositoryRequest;
import com.bu.service.repositoryindexer.api.ArtifactApi.ManuscriptRequest;
import com.bu.service.repositoryindexer.api.ArtifactApi.VideoRequest;
import com.bu.service.repositoryindexer.entity.ArtifactType;
import com.bu.service.repositoryindexer.featureservice.ArtifactService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Valid;
import jakarta.validation.Validator;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MultipartHttpServletRequest;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Every endpoint requires a valid bearer token (see {@code SecurityConfig}); the {@link Caller} argument comes only
 * from that token (C3). Row-level rules are enforced in {@link ArtifactService}.
 */
@RestController
@RequestMapping("/api/v1/projects/{projectId}/artifacts")
public class ArtifactController
{
    private static final String FILE_PART = "file";

    private final ArtifactService artifacts;
    private final ObjectMapper objectMapper;
    private final Validator validator;

    public ArtifactController( ArtifactService artifacts, ObjectMapper objectMapper, Validator validator )
    {
        this.artifacts = artifacts;
        this.objectMapper = objectMapper;
        this.validator = validator;
    }

    @GetMapping
    public List<ArtifactResponse> getAll(
            @PathVariable UUID projectId,
            @RequestParam(defaultValue = "0") @Min(0) @Max(10_000) int page,
            @RequestParam(defaultValue = PagingDefaults.SIZE) @Min(1) @Max(PagingDefaults.MAX_SIZE) int size
    )
    {
        return artifacts.getAll( projectId, page, size );
    }

    @GetMapping("/{artifactType}")
    public List<ArtifactResponse> getByType(
            @PathVariable UUID projectId,
            @PathVariable String artifactType,
            @RequestParam(defaultValue = "0") @Min(0) @Max(10_000) int page,
            @RequestParam(defaultValue = PagingDefaults.SIZE) @Min(1) @Max(PagingDefaults.MAX_SIZE) int size
    )
    {
        return artifacts.getByType( projectId, ArtifactType.fromPathToken( artifactType ), page, size );
    }

    @PostMapping("/repositories")
    public ResponseEntity<ArtifactResponse> createRepository(
            @PathVariable UUID projectId,
            @Valid @RequestBody GitRepositoryRequest request,
            Caller caller
    )
    {
        return created( artifacts.createRepository( projectId, request, caller ) );
    }

    @PostMapping("/manuscripts")
    public ResponseEntity<ArtifactResponse> createManuscript(
            @PathVariable UUID projectId,
            @Valid @RequestBody ManuscriptRequest request,
            Caller caller
    )
    {
        return created( artifacts.createManuscript( projectId, request, caller ) );
    }

    @PostMapping("/videos")
    public ResponseEntity<ArtifactResponse> createVideo(
            @PathVariable UUID projectId,
            @Valid @RequestBody VideoRequest request,
            Caller caller
    )
    {
        return created( artifacts.createVideo( projectId, request, caller ) );
    }

    @GetMapping("/{artifactType}/{artifactId}")
    public ArtifactResponse getById(
            @PathVariable UUID projectId,
            @PathVariable String artifactType,
            @PathVariable UUID artifactId
    )
    {
        return artifacts.getById( projectId, ArtifactType.fromPathToken( artifactType ), artifactId );
    }

    @PutMapping("/{artifactType}/{artifactId}")
    public ArtifactResponse update(
            @PathVariable UUID projectId,
            @PathVariable String artifactType,
            @PathVariable UUID artifactId,
            @RequestBody JsonNode request,
            Caller caller
    ) throws IOException
    {
        return switch ( ArtifactType.fromPathToken( artifactType ) )
        {
            case REPOSITORIES -> artifacts.updateRepository(
                    projectId,
                    artifactId,
                    validated( request, GitRepositoryRequest.class ),
                    caller
            );
            case MANUSCRIPTS -> artifacts.updateManuscript(
                    projectId,
                    artifactId,
                    validated( request, ManuscriptRequest.class ),
                    caller
            );
            case VIDEOS -> artifacts.updateVideo(
                    projectId,
                    artifactId,
                    validated( request, VideoRequest.class ),
                    caller
            );
        };
    }

    @DeleteMapping("/{artifactType}/{artifactId}")
    public ResponseEntity<Void> delete(
            @PathVariable UUID projectId,
            @PathVariable String artifactType,
            @PathVariable UUID artifactId,
            Caller caller
    )
    {
        artifacts.softDelete( projectId, ArtifactType.fromPathToken( artifactType ), artifactId, caller );
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/manuscripts/{artifactId}/file")
    public ResponseEntity<FileMetadataResponse> uploadManuscriptFile(
            @PathVariable UUID projectId,
            @PathVariable UUID artifactId,
            @RequestPart(FILE_PART) MultipartFile file,
            MultipartHttpServletRequest multipartRequest,
            Caller caller
    ) throws IOException
    {
        // C8: the multipart form has exactly one field, "file"; anything else is an unknown field.
        if ( !multipartRequest.getParameterMap().isEmpty()
                || !Set.of( FILE_PART ).equals( multipartRequest.getMultiFileMap().keySet() )
                || multipartRequest.getMultiFileMap().get( FILE_PART ).size() != 1 )
        {
            throw new ArtifactService.InvalidUploadException();
        }
        ArtifactService.FileUploadResult result = artifacts.uploadFile( projectId, artifactId, file, caller );
        if ( result.replacing() )
        {
            return ResponseEntity.ok( result.file() );
        }
        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri().build().toUri();
        return ResponseEntity.created( location ).body( result.file() );
    }

    @GetMapping("/manuscripts/{artifactId}/file")
    public ResponseEntity<byte[]> downloadManuscriptFile(
            @PathVariable UUID projectId,
            @PathVariable UUID artifactId,
            Caller caller
    )
    {
        ArtifactService.FileDownload file = artifacts.getFile( projectId, artifactId, caller );
        return ResponseEntity.ok()
                .contentType( MediaType.parseMediaType( file.mediaType() ) )
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename( file.originalFilename(), StandardCharsets.UTF_8 )
                                .build()
                                .toString()
                )
                .body( file.content() );
    }

    @DeleteMapping("/manuscripts/{artifactId}/file")
    public ResponseEntity<Void> deleteManuscriptFile(
            @PathVariable UUID projectId,
            @PathVariable UUID artifactId,
            Caller caller
    )
    {
        artifacts.deleteFile( projectId, artifactId, caller );
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/manuscripts/download")
    public ResponseEntity<byte[]> downloadManuscriptsZip( @PathVariable UUID projectId, Caller caller )
            throws IOException
    {
        return ResponseEntity.ok()
                .contentType( MediaType.parseMediaType( "application/zip" ) )
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename( "manuscripts.zip" ).build().toString()
                )
                .body( artifacts.downloadManuscriptsZip( projectId, caller ) );
    }

    /** C8: the update body is bound with unknown-field rejection and then bean-validated like the create bodies. */
    private <T> T validated( JsonNode request, Class<T> type ) throws IOException
    {
        T value = objectMapper.treeToValue( request, type );
        if ( value == null )
        {
            throw new ConstraintViolationException( "Request body is required", Set.of() );
        }
        Set<ConstraintViolation<T>> violations = validator.validate( value );
        if ( !violations.isEmpty() )
        {
            throw new ConstraintViolationException( violations );
        }
        return value;
    }

    private ResponseEntity<ArtifactResponse> created( ArtifactResponse response )
    {
        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .path( "/{id}" )
                .buildAndExpand( response.id() )
                .toUri();
        return ResponseEntity.created( location ).body( response );
    }
}
