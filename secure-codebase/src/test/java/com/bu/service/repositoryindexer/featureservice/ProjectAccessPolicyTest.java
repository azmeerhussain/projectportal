/*
 * PA3 secure codebase: Java 17, Spring Boot 3.3.5, Gradle 9.6.0.
 * Agent Contribution Weight: [100%] Agent Generated / [0%] Human Refactored.
 * Human verification: Pending
 */

package com.bu.service.repositoryindexer.featureservice;

import com.bu.security.Caller;
import com.bu.service.repositoryindexer.entity.AcademicUnit;
import com.bu.service.repositoryindexer.entity.Project;
import com.bu.service.repositoryindexer.entity.ProjectMember;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProjectAccessPolicyTest
{
    private static final UUID COURSE = UUID.randomUUID();
    private static final UUID LAB = UUID.randomUUID();
    private static final UUID DEPARTMENT = UUID.randomUUID();

    private final ProjectAccessPolicy policy = new ProjectAccessPolicy( new InstructorDirectory( Map.of(
            "alice", Set.of( COURSE ),
            "carol", Set.of( LAB ),
            "dept-head", Set.of( DEPARTMENT )
    ) ) );

    @Test
    void creatorMembersAndAdminMayModify()
    {
        Project project = project( List.of() );

        assertThat( policy.canModify( project, caller( "creator" ) ) ).isTrue();
        assertThat( policy.canModify( project, caller( "member" ) ) ).isTrue();
        assertThat( policy.canModify( project, caller( "admin-user", Caller.ROLE_ADMIN ) ) ).isTrue();
        assertThat( policy.canModify( project, caller( "stranger" ) ) ).isFalse();
        assertThat( policy.canModify( project, caller( "alice", Caller.ROLE_FACULTY_INSTRUCTOR ) ) ).isFalse();
    }

    @Test
    void linkedFacultyInstructorMayDownload()
    {
        Project project = project( List.of(
                new AcademicUnit( COURSE, "CS-1", "Course" ),
                new AcademicUnit( DEPARTMENT, "Dept", "D", AcademicUnit.Type.DEPARTMENT )
        ) );

        assertThat( policy.canDownloadManuscripts( project, caller( "alice", Caller.ROLE_FACULTY_INSTRUCTOR ) ) ).isTrue();
        assertThat( policy.canDownloadManuscripts( project, caller( "alice" ) ) ).isFalse();
        assertThat( policy.canDownloadManuscripts( project, caller( "carol", Caller.ROLE_FACULTY_INSTRUCTOR ) ) ).isFalse();
        // Departments are not a course or lab link.
        assertThat( policy.canDownloadManuscripts( project, caller( "dept-head", Caller.ROLE_FACULTY_INSTRUCTOR ) ) )
                .isFalse();
        assertThat( policy.canDownloadManuscripts( project, caller( "member" ) ) ).isTrue();
    }

    @Test
    void denialsLookLikeMissingRecordsExceptPurge()
    {
        Project project = project( List.of() );

        assertThatThrownBy( () -> policy.requireModify( project, caller( "stranger" ) ) )
                .isInstanceOf( RecordNotFoundException.class );
        assertThatThrownBy( () -> policy.requireDownload( project, caller( "stranger" ) ) )
                .isInstanceOf( RecordNotFoundException.class );
        assertThatThrownBy( () -> policy.requireAdmin( caller( "creator" ) ) )
                .isInstanceOf( AccessDeniedException.class );
    }

    private static Project project( List<AcademicUnit> units )
    {
        Project project = new Project( "P", null, 1, "creator" );
        project.setId( UUID.randomUUID() );
        project.getMembers().add( new ProjectMember( project, "member", "student" ) );
        project.setAcademicUnits( units );
        return project;
    }

    private static Caller caller( String subject, String... roles )
    {
        return new Caller( subject, Set.of( roles ) );
    }
}
