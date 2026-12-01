/*
 * PA3 secure codebase (from A2 functional baseline): Java 17, Spring Boot 3.3.5, Gradle 9.6.0.
 * Agent Contribution Weight: [100%] Agent Generated / [0%] Human Refactored.
 * Human verification: Pending
 */

package com.bu.service.repositoryindexer.featureservice;

import com.bu.repository.AcademicUnitRepository;
import com.bu.repository.ProjectRepository;
import com.bu.security.Caller;
import com.bu.service.repositoryindexer.api.ProjectApi.MemberRequest;
import com.bu.service.repositoryindexer.api.ProjectApi.MemberResponse;
import com.bu.service.repositoryindexer.api.ProjectApi.ProjectRequest;
import com.bu.service.repositoryindexer.api.ProjectApi.ProjectResponse;
import com.bu.service.repositoryindexer.entity.AcademicUnit;
import com.bu.service.repositoryindexer.entity.Artifact;
import com.bu.service.repositoryindexer.entity.ArtifactType;
import com.bu.service.repositoryindexer.entity.Project;
import com.bu.service.repositoryindexer.entity.ProjectMember;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

@Service
@Transactional
public class ProjectService
{
    private static final int ACTIVE = 0;
    private static final int DELETED = 1;
    static final String CREATOR_MEMBER_ROLE = "owner";

    private final ProjectRepository projects;
    private final AcademicUnitRepository academicUnits;
    private final ProjectAccessPolicy access;

    public ProjectService( ProjectRepository projects, AcademicUnitRepository academicUnits, ProjectAccessPolicy access )
    {
        this.projects = projects;
        this.academicUnits = academicUnits;
        this.access = access;
    }

    /**
     * C3: the owner is the caller's token sub, stored on the record and added as a project member. Nothing in the
     * request body can set or change it.
     */
    public ProjectResponse create( ProjectRequest request, Caller caller )
    {
        long now = System.currentTimeMillis();
        Project project = new Project( request.title(), request.description(), now, caller.subject() );
        replaceAssociations( project, request );
        boolean creatorListed = project.getMembers().stream()
                .anyMatch( member -> caller.subject().equals( member.getMemberId() ) );
        if ( !creatorListed )
        {
            project.getMembers().add( new ProjectMember( project, caller.subject(), CREATOR_MEMBER_ROLE ) );
        }
        return toResponse( projects.save( project ) );
    }

    /** C4/C5: any authenticated caller may read project profiles; missing records are 404. */
    @Transactional(readOnly = true)
    public ProjectResponse getById( UUID id )
    {
        return toResponse( activeProject( id ) );
    }

    /** T1: results are paged ({@code page}, {@code size}); every authenticated caller may search metadata. */
    @Transactional(readOnly = true)
    public List<ProjectResponse> search(
            String keyword,
            UUID labId,
            UUID departmentId,
            UUID courseId,
            ArtifactType artifactType,
            Long createdFrom,
            Long createdTo,
            int page,
            int size
    )
    {
        String normalizedKeyword = keyword == null ? null : keyword.toLowerCase( Locale.ROOT );
        return projects.findAllByDeleted( ACTIVE ).stream()
                .filter( project -> matchesTimeRange( project, createdFrom, createdTo ) )
                .filter( project -> matchesUnit( project, labId, AcademicUnit.Type.LAB ) )
                .filter( project -> matchesUnit( project, departmentId, AcademicUnit.Type.DEPARTMENT ) )
                .filter( project -> matchesUnit( project, courseId, AcademicUnit.Type.COURSE ) )
                .filter( project -> artifactType == null || hasActiveArtifactType( project, artifactType ) )
                .filter( project -> normalizedKeyword == null || matchesKeyword( project, normalizedKeyword ) )
                .skip( (long) page * size )
                .limit( size )
                .map( this::toResponse )
                .toList();
    }

    /** C4/C5: only members (including the creator) or admin; anyone else gets 404. */
    public ProjectResponse update( UUID id, ProjectRequest request, Caller caller )
    {
        Project project = activeProject( id );
        access.requireModify( project, caller );
        boolean scalarFieldsChanged = !Objects.equals( project.getTitle(), request.title() )
                || !Objects.equals( project.getDescription(), request.description() );
        project.setTitle( request.title() );
        project.setDescription( request.description() );
        if ( scalarFieldsChanged )
        {
            project.setRevisionVersion( project.getRevisionVersion() + 1 );
            project.setUpdatedAt( Math.max( System.currentTimeMillis(), project.getUpdatedAt() + 1 ) );
        }
        replaceAssociations( project, request );
        return toResponse( projects.save( project ) );
    }

    /** C4/C5: only members (including the creator) or admin; anyone else gets 404. */
    public void softDelete( UUID id, Caller caller )
    {
        Project project = activeProject( id );
        access.requireModify( project, caller );
        project.setDeleted( DELETED );
        project.setUpdatedAt( Math.max( System.currentTimeMillis(), project.getUpdatedAt() + 1 ) );
        projects.save( project );
    }

    /** C4: admin only (also enforced by the security filter chain). */
    public int purgeDeleted( Caller caller )
    {
        access.requireAdmin( caller );
        List<Project> deletedProjects = projects.findAllByDeleted( DELETED );
        projects.deleteAll( deletedProjects );
        return deletedProjects.size();
    }

    private Project activeProject( UUID id )
    {
        return projects.findByIdAndDeleted( id, ACTIVE ).orElseThrow( RecordNotFoundException::new );
    }

    private void replaceAssociations( Project project, ProjectRequest request )
    {
        List<ProjectMember> members = request.members().stream()
                .map( member -> toMember( project, member ) )
                .toList();
        project.getMembers().clear();
        project.getMembers().addAll( members );

        List<UUID> ids = new ArrayList<>();
        ids.addAll( request.labIds() );
        ids.addAll( request.departmentIds() );
        ids.addAll( request.courseIds() );
        project.setAcademicUnits( academicUnits.findAllById( ids ) );
    }

    private ProjectMember toMember( Project project, MemberRequest member )
    {
        return new ProjectMember( project, member.memberId(), member.role() );
    }

    private boolean matchesTimeRange( Project project, Long createdFrom, Long createdTo )
    {
        return (createdFrom == null || project.getCreatedAt() >= createdFrom)
                && (createdTo == null || project.getCreatedAt() <= createdTo);
    }

    private boolean matchesUnit( Project project, UUID id, AcademicUnit.Type type )
    {
        return id == null || project.getAcademicUnits().stream()
                .anyMatch( unit -> unit.getType() == type && unit.getId().equals( id ) );
    }

    private boolean hasActiveArtifactType( Project project, ArtifactType type )
    {
        return project.getArtifacts().stream()
                .anyMatch( artifact -> artifact.getDeleted() == ACTIVE && artifact.getArtifactType() == type );
    }

    private boolean matchesKeyword( Project project, String keyword )
    {
        if ( contains( project.getTitle(), keyword ) || contains( project.getDescription(), keyword ) )
        {
            return true;
        }

        return project.getArtifacts().stream()
                .filter( artifact -> artifact.getDeleted() == ACTIVE )
                .anyMatch( artifact -> matchesArtifactKeyword( artifact, keyword ) );
    }

    private boolean matchesArtifactKeyword( Artifact artifact, String keyword )
    {
        return contains( artifact.typePathToken(), keyword )
                || contains( artifact.getRepoUrl(), keyword )
                || contains( artifact.getTargetBranch(), keyword )
                || contains( artifact.getPrimaryTechStack(), keyword )
                || contains( artifact.getTotalCommitCount(), keyword )
                || contains( artifact.getLatestCommitTimestamp(), keyword )
                || contains( artifact.getTitle(), keyword )
                || contains( artifact.getAbstractText(), keyword )
                || contains( artifact.getYear(), keyword )
                || contains( artifact.getPublisherName(), keyword )
                || contains( artifact.getPublisherVenue(), keyword )
                || contains( artifact.getVideoUrl(), keyword )
                || contains( artifact.getThumbnailUrl(), keyword )
                || contains( artifact.getDurationMillis(), keyword )
                || contains( artifact.getDescription(), keyword )
                || artifact.getAuthors().stream().anyMatch( author -> contains( author, keyword ) )
                || artifact.getKeywords().stream().anyMatch( value -> contains( value, keyword ) )
                || artifact.getManuscriptFile() != null
                && (contains( artifact.getManuscriptFile().getSha256(), keyword )
                || contains( artifact.getManuscriptFile().getOriginalFilename(), keyword )
                || contains( artifact.getManuscriptFile().getMediaType(), keyword ));
    }

    private boolean contains( Object value, String keyword )
    {
        return value != null && value.toString().toLowerCase( Locale.ROOT ).contains( keyword );
    }

    private ProjectResponse toResponse( Project project )
    {
        List<MemberResponse> members = project.getMembers().stream()
                .map( member -> new MemberResponse( member.getMemberId(), member.getRole() ) )
                .toList();
        List<UUID> labIds = project.getAcademicUnits().stream()
                .filter( unit -> unit.getType() == AcademicUnit.Type.LAB )
                .map( AcademicUnit::getId )
                .toList();
        List<UUID> departmentIds = project.getAcademicUnits().stream()
                .filter( unit -> unit.getType() == AcademicUnit.Type.DEPARTMENT )
                .map( AcademicUnit::getId )
                .toList();
        List<UUID> courseIds = project.getAcademicUnits().stream()
                .filter( unit -> unit.getType() == AcademicUnit.Type.COURSE )
                .map( AcademicUnit::getId )
                .toList();
        return new ProjectResponse(
                project.getId(),
                project.getTitle(),
                project.getDescription(),
                project.getCreatedAt(),
                project.getUpdatedAt(),
                project.getRevisionVersion(),
                members,
                labIds,
                departmentIds,
                courseIds
        );
    }
}
