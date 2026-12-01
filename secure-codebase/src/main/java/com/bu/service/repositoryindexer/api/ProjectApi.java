/*
 * PA3 secure codebase (from A2 functional baseline): Java 17, Spring Boot 3.3.5, Gradle 9.6.0.
 * Agent Contribution Weight: [100%] Agent Generated / [0%] Human Refactored.
 * Human verification: Pending
 */

package com.bu.service.repositoryindexer.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public final class ProjectApi
{
    private ProjectApi()
    {
    }

    /**
     * C8: a project member entry. {@code memberId} is a token sub; it is never used as the project owner (C3).
     */
    public record MemberRequest(
            @NotBlank @Size(max = 255) @Pattern(regexp = ValidationRules.IDENTIFIER) String memberId,
            @NotBlank @Size(max = 64) @Pattern(regexp = ValidationRules.SINGLE_LINE) String role
    )
    {
    }

    public record MemberResponse( String memberId, String role )
    {
    }

    /**
     * C8: unknown JSON fields are rejected globally; null lists are treated as empty.
     */
    public record ProjectRequest(
            @NotBlank @Size(max = 255) @Pattern(regexp = ValidationRules.SINGLE_LINE) String title,
            @Size(max = 10_000) String description,
            @Size(max = 100) List<@NotNull @Valid MemberRequest> members,
            @Size(max = 20) List<@NotNull UUID> labIds,
            @Size(max = 20) List<@NotNull UUID> departmentIds,
            @Size(max = 20) List<@NotNull UUID> courseIds
    )
    {
        public ProjectRequest
        {
            members = members == null ? List.of() : members;
            labIds = labIds == null ? List.of() : labIds;
            departmentIds = departmentIds == null ? List.of() : departmentIds;
            courseIds = courseIds == null ? List.of() : courseIds;
        }
    }

    public record ProjectResponse(
            UUID id,
            String title,
            String description,
            long createdAt,
            long updatedAt,
            int revisionVersion,
            List<MemberResponse> members,
            List<UUID> labIds,
            List<UUID> departmentIds,
            List<UUID> courseIds
    )
    {
    }

    public record PurgeResponse( int purgedProjectCount )
    {
    }
}
