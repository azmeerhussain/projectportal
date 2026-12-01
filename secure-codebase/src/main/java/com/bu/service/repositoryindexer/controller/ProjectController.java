/*
 * PA3 secure codebase (from A2 functional baseline): Java 17, Spring Boot 3.3.5, Gradle 9.6.0.
 * Agent Contribution Weight: [100%] Agent Generated / [0%] Human Refactored.
 * Human verification: Pending
 */

package com.bu.service.repositoryindexer.controller;

import com.bu.security.Caller;
import com.bu.service.repositoryindexer.api.ProjectApi.ProjectRequest;
import com.bu.service.repositoryindexer.api.ProjectApi.ProjectResponse;
import com.bu.service.repositoryindexer.api.ProjectApi.PurgeResponse;
import com.bu.service.repositoryindexer.api.ValidationRules;
import com.bu.service.repositoryindexer.entity.ArtifactType;
import com.bu.service.repositoryindexer.featureservice.ProjectService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.UUID;

/**
 * Every endpoint requires a valid bearer token (see {@code SecurityConfig}); the {@link Caller} argument comes only
 * from that token (C3).
 */
@RestController
@RequestMapping("/api/v1/projects")
public class ProjectController
{
    private final ProjectService projects;

    public ProjectController( ProjectService projects )
    {
        this.projects = projects;
    }

    /** T1: optional {@code page}/{@code size} paging (default first 50, max 100 per page). C8: bounded filters. */
    @GetMapping
    public List<ProjectResponse> search(
            @RequestParam(required = false) @Size(max = 200) @Pattern(regexp = ValidationRules.SINGLE_LINE)
            String keyword,
            @RequestParam(required = false) UUID labId,
            @RequestParam(required = false) UUID departmentId,
            @RequestParam(required = false) UUID courseId,
            @RequestParam(required = false) @Pattern(regexp = "repositories|manuscripts|videos") String artifactType,
            @RequestParam(name = "timeRange.createdFrom", required = false) @PositiveOrZero Long createdFrom,
            @RequestParam(name = "timeRange.createdTo", required = false) @PositiveOrZero Long createdTo,
            @RequestParam(defaultValue = "0") @Min(0) @Max(10_000) int page,
            @RequestParam(defaultValue = PagingDefaults.SIZE) @Min(1) @Max(PagingDefaults.MAX_SIZE) int size
    )
    {
        ArtifactType type = artifactType == null ? null : ArtifactType.fromPathToken( artifactType );
        return projects.search( keyword, labId, departmentId, courseId, type, createdFrom, createdTo, page, size );
    }

    @PostMapping
    public ResponseEntity<ProjectResponse> create( @Valid @RequestBody ProjectRequest request, Caller caller )
    {
        ProjectResponse response = projects.create( request, caller );
        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .path( "/{id}" )
                .buildAndExpand( response.id() )
                .toUri();
        return ResponseEntity.created( location ).body( response );
    }

    @GetMapping("/{projectId}")
    public ProjectResponse getById( @PathVariable UUID projectId )
    {
        return projects.getById( projectId );
    }

    @PutMapping("/{projectId}")
    public ProjectResponse update(
            @PathVariable UUID projectId,
            @Valid @RequestBody ProjectRequest request,
            Caller caller
    )
    {
        return projects.update( projectId, request, caller );
    }

    @DeleteMapping("/{projectId}")
    public ResponseEntity<Void> delete( @PathVariable UUID projectId, Caller caller )
    {
        projects.softDelete( projectId, caller );
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/purge")
    public ResponseEntity<PurgeResponse> purge( Caller caller )
    {
        return ResponseEntity.ok( new PurgeResponse( projects.purgeDeleted( caller ) ) );
    }
}
