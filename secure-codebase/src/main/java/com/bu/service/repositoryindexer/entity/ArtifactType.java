/*
 * PA3 secure codebase (from A2 functional baseline): Java 17, Spring Boot 3.3.5, Gradle 9.6.0.
 * Agent Contribution Weight: [100%] Agent Generated / [0%] Human Refactored.
 * Human verification: Pending
 */

package com.bu.service.repositoryindexer.entity;

public enum ArtifactType
{
    REPOSITORIES( "repositories" ),
    MANUSCRIPTS( "manuscripts" ),
    VIDEOS( "videos" );

    private final String pathToken;

    ArtifactType( String pathToken )
    {
        this.pathToken = pathToken;
    }

    public static ArtifactType fromPathToken( String pathToken )
    {
        for ( ArtifactType type : values() )
        {
            if ( type.pathToken.equals( pathToken ) )
            {
                return type;
            }
        }
        // T2: never echo the caller's value into exception messages (they can reach logs).
        throw new UnknownArtifactTypeException();
    }

    public static boolean isPathToken( String pathToken )
    {
        for ( ArtifactType type : values() )
        {
            if ( type.pathToken.equals( pathToken ) )
            {
                return true;
            }
        }
        return false;
    }

    public String pathToken()
    {
        return pathToken;
    }

    public static final class UnknownArtifactTypeException extends IllegalArgumentException
    {
        public UnknownArtifactTypeException()
        {
            super( "Unknown artifact type" );
        }
    }
}
