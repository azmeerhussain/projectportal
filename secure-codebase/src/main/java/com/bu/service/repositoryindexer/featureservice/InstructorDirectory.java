/*
 * PA3 secure codebase: Java 17, Spring Boot 3.3.5, Gradle 9.6.0.
 * Agent Contribution Weight: [100%] Agent Generated / [0%] Human Refactored.
 * Human verification: Pending
 */

package com.bu.service.repositoryindexer.featureservice;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * C4: read-only mapping of token subs to the courses and labs they teach or run, loaded from the
 * {@code instructorAssignments} section of {@code fixtures/academic-units.json}. Used only for the
 * faculty_instructor manuscript download rule.
 */
@Component
public class InstructorDirectory
{
    private final Map<String, Set<UUID>> unitsBySubject;

    @Autowired
    public InstructorDirectory( @Value("${app.access.instructor-assignments}") Resource assignments ) throws IOException
    {
        this( read( assignments ) );
    }

    public InstructorDirectory( Map<String, Set<UUID>> unitsBySubject )
    {
        Map<String, Set<UUID>> copy = new HashMap<>();
        unitsBySubject.forEach( ( subject, units ) -> copy.put( subject, Set.copyOf( units ) ) );
        this.unitsBySubject = Map.copyOf( copy );
    }

    public Set<UUID> linkedUnits( String subject )
    {
        return unitsBySubject.getOrDefault( subject, Set.of() );
    }

    private static Map<String, Set<UUID>> read( Resource resource ) throws IOException
    {
        Map<String, Set<UUID>> result = new HashMap<>();
        try ( InputStream input = resource.getInputStream() )
        {
            JsonNode assignments = new ObjectMapper().readTree( input ).path( "instructorAssignments" );
            for ( JsonNode assignment : assignments )
            {
                Set<UUID> units = new HashSet<>();
                assignment.path( "courseIds" ).forEach( id -> units.add( UUID.fromString( id.asText() ) ) );
                assignment.path( "labIds" ).forEach( id -> units.add( UUID.fromString( id.asText() ) ) );
                result.computeIfAbsent( assignment.path( "sub" ).asText(), ignored -> new HashSet<>() ).addAll( units );
            }
        }
        result.remove( "" );
        return result;
    }
}
