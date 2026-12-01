/*
 * PA3 secure codebase (from A2 functional baseline): Java 17, Spring Boot 3.3.5, Gradle 9.6.0.
 * Agent Contribution Weight: [100%] Agent Generated / [0%] Human Refactored.
 * Human verification: Pending
 */

package com.bu.service.repositoryindexer.api;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public final class ArtifactApi
{
    private ArtifactApi()
    {
    }

    public interface ArtifactResponse
    {
        UUID id();

        UUID projectId();

        String artifactType();
    }

    /** C8: bounds, lengths and allowed URL schemes for repository artifacts. */
    public record GitRepositoryRequest(
            @Size(max = ValidationRules.MAX_URL_LENGTH) @Pattern(regexp = ValidationRules.HTTP_URL) String repoUrl,
            @Size(max = 255) @Pattern(regexp = ValidationRules.SINGLE_LINE) String targetBranch,
            @Size(max = 255) @Pattern(regexp = ValidationRules.SINGLE_LINE) String primaryTechStack,
            @PositiveOrZero @Max(100_000_000) Integer totalCommitCount,
            @PositiveOrZero @Max(ValidationRules.MAX_EPOCH_MILLIS) Long latestCommitTimestamp
    )
    {
    }

    public record PublisherRequest(
            @Size(max = 255) @Pattern(regexp = ValidationRules.SINGLE_LINE) String name,
            @Size(max = 255) @Pattern(regexp = ValidationRules.SINGLE_LINE) String venue
    )
    {
    }

    public record PublisherResponse( String name, String venue )
    {
    }

    /** C8: bounds and lengths for manuscript metadata; null lists are treated as empty. */
    public record ManuscriptRequest(
            @Size(max = 255) @Pattern(regexp = ValidationRules.SINGLE_LINE) String title,
            @JsonProperty("abstract") @Size(max = ValidationRules.MAX_TEXT_LENGTH) String abstractText,
            @Size(max = 50) List<@NotBlank @Size(max = 255) @Pattern(regexp = ValidationRules.SINGLE_LINE) String> authors,
            @Size(max = 50) List<@NotBlank @Size(max = 255) @Pattern(regexp = ValidationRules.SINGLE_LINE) String> keywords,
            @Min(1000) @Max(9999) Integer year,
            @Valid PublisherRequest publisher
    )
    {
        public ManuscriptRequest
        {
            authors = authors == null ? List.of() : authors;
            keywords = keywords == null ? List.of() : keywords;
        }
    }

    /** C8: bounds, lengths and allowed URL schemes for video artifacts. */
    public record VideoRequest(
            @Size(max = ValidationRules.MAX_URL_LENGTH) @Pattern(regexp = ValidationRules.HTTP_URL) String videoUrl,
            @Size(max = ValidationRules.MAX_URL_LENGTH) @Pattern(regexp = ValidationRules.HTTP_URL) String thumbnailUrl,
            @PositiveOrZero @Max(ValidationRules.MAX_VIDEO_DURATION_MILLIS) Long durationMillis,
            @Size(max = ValidationRules.MAX_TEXT_LENGTH) String description
    )
    {
    }

    public record FileMetadataResponse(
            String sha256,
            String originalFilename,
            String mediaType
    )
    {
    }

    public record GitRepositoryResponse(
            UUID id,
            UUID projectId,
            String artifactType,
            String repoUrl,
            String targetBranch,
            String primaryTechStack,
            Integer totalCommitCount,
            Long latestCommitTimestamp
    ) implements ArtifactResponse
    {
    }

    public record ManuscriptResponse(
            UUID id,
            UUID projectId,
            String artifactType,
            String title,
            @JsonProperty("abstract") String abstractText,
            List<String> authors,
            List<String> keywords,
            Integer year,
            PublisherResponse publisher,
            FileMetadataResponse file
    ) implements ArtifactResponse
    {
    }

    public record VideoResponse(
            UUID id,
            UUID projectId,
            String artifactType,
            String videoUrl,
            String thumbnailUrl,
            Long durationMillis,
            String description
    ) implements ArtifactResponse
    {
    }
}
