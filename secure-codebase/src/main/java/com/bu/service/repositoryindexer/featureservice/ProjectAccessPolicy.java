/*
 * PA3 secure codebase: Java 17, Spring Boot 3.3.5, Gradle 9.6.0.
 * Agent Contribution Weight: [100%] Agent Generated / [0%] Human Refactored.
 * Human verification: Pending
 */

package com.bu.service.repositoryindexer.featureservice;

import com.bu.security.Caller;
import com.bu.security.LogSanitizer;
import com.bu.service.repositoryindexer.entity.AcademicUnit;
import com.bu.service.repositoryindexer.entity.Project;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.UUID;

/**
 * C4/C5: the service-context role and row rules, applied by the feature services on every single-record operation.
 * <ul>
 *     <li>Any authenticated caller may read project profiles and artifact metadata and search.</li>
 *     <li>Only project members (including the creator) or admin may update/delete a project or change its
 *     artifacts and manuscript files.</li>
 *     <li>Only members, admin, or a faculty_instructor linked to one of the project's courses or labs may download
 *     manuscript file content.</li>
 *     <li>Only admin may purge.</li>
 * </ul>
 * Record-level denials throw {@link RecordNotFoundException} (404), so callers cannot learn that the record exists.
 */
@Component
public class ProjectAccessPolicy
{
    private static final Logger LOG = LoggerFactory.getLogger( ProjectAccessPolicy.class );

    private final InstructorDirectory instructors;

    public ProjectAccessPolicy( InstructorDirectory instructors )
    {
        this.instructors = instructors;
    }

    public boolean canModify( Project project, Caller caller )
    {
        return caller.isAdmin() || isMember( project, caller );
    }

    public boolean canDownloadManuscripts( Project project, Caller caller )
    {
        return canModify( project, caller ) || isLinkedInstructor( project, caller );
    }

    public void requireModify( Project project, Caller caller )
    {
        if ( !canModify( project, caller ) )
        {
            throw denied( project, caller, "modify" );
        }
    }

    public void requireDownload( Project project, Caller caller )
    {
        if ( !canDownloadManuscripts( project, caller ) )
        {
            throw denied( project, caller, "download" );
        }
    }

    public void requireAdmin( Caller caller )
    {
        if ( !caller.isAdmin() )
        {
            LOG.warn( "Access denied: sub={} action=purge", LogSanitizer.clean( caller.subject() ) );
            throw new AccessDeniedException( "Admin role required" );
        }
    }

    private boolean isMember( Project project, Caller caller )
    {
        return caller.subject().equals( project.getCreatedBy() )
                || project.getMembers().stream().anyMatch( member -> caller.subject().equals( member.getMemberId() ) );
    }

    private boolean isLinkedInstructor( Project project, Caller caller )
    {
        if ( !caller.hasRole( Caller.ROLE_FACULTY_INSTRUCTOR ) )
        {
            return false;
        }
        Set<UUID> linkedUnits = instructors.linkedUnits( caller.subject() );
        return project.getAcademicUnits().stream()
                .filter( unit -> unit.getType() == AcademicUnit.Type.COURSE || unit.getType() == AcademicUnit.Type.LAB )
                .anyMatch( unit -> linkedUnits.contains( unit.getId() ) );
    }

    private RecordNotFoundException denied( Project project, Caller caller, String action )
    {
        LOG.warn(
                "Access denied: sub={} action={} project={}",
                LogSanitizer.clean( caller.subject() ),
                action,
                project.getId()
        );
        return new RecordNotFoundException();
    }
}
