/*
 * PA3 secure codebase: Java 17, Spring Boot 3.3.5, Gradle 9.6.0.
 * Agent Contribution Weight: [100%] Agent Generated / [0%] Human Refactored.
 * Human verification: Pending
 */

package com.bu.security;

import java.util.Objects;
import java.util.Set;

/**
 * C3: the authenticated caller. {@code subject} is the token's {@code sub}; {@code roles} come only from the token's
 * {@code roles} claim. Never built from request bodies.
 */
public record Caller( String subject, Set<String> roles )
{
    public static final String ROLE_ADMIN = "admin";
    public static final String ROLE_FACULTY_INSTRUCTOR = "faculty_instructor";

    public Caller
    {
        Objects.requireNonNull( subject, "subject" );
        roles = Set.copyOf( roles );
    }

    public boolean hasRole( String role )
    {
        return roles.contains( role );
    }

    public boolean isAdmin()
    {
        return hasRole( ROLE_ADMIN );
    }
}
