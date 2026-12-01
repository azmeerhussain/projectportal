/*
 * PA3 secure codebase (from A2 functional baseline): Java 17, Spring Boot 3.3.5, Gradle 9.6.0.
 * Agent Contribution Weight: [100%] Agent Generated / [0%] Human Refactored.
 * Human verification: Pending
 */

package com.bu.service.repositoryindexer.featureservice;

import com.bu.repository.ArtifactRepository;
import com.bu.repository.ProjectRepository;
import com.bu.security.Caller;
import com.bu.security.ManuscriptCipher;
import com.bu.service.repositoryindexer.api.ArtifactApi.ArtifactResponse;
import com.bu.service.repositoryindexer.api.ArtifactApi.FileMetadataResponse;
import com.bu.service.repositoryindexer.api.ArtifactApi.GitRepositoryRequest;
import com.bu.service.repositoryindexer.api.ArtifactApi.GitRepositoryResponse;
import com.bu.service.repositoryindexer.api.ArtifactApi.ManuscriptRequest;
import com.bu.service.repositoryindexer.api.ArtifactApi.ManuscriptResponse;
import com.bu.service.repositoryindexer.api.ArtifactApi.PublisherRequest;
import com.bu.service.repositoryindexer.api.ArtifactApi.PublisherResponse;
import com.bu.service.repositoryindexer.api.ArtifactApi.VideoRequest;
import com.bu.service.repositoryindexer.api.ArtifactApi.VideoResponse;
import com.bu.service.repositoryindexer.api.ValidationRules;
import com.bu.service.repositoryindexer.entity.Artifact;
import com.bu.service.repositoryindexer.entity.ArtifactType;
import com.bu.service.repositoryindexer.entity.ManuscriptFile;
import com.bu.service.repositoryindexer.entity.Project;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Service
@Transactional
public class ArtifactService
{
    private static final int ACTIVE = 0;
    private static final int DELETED = 1;
    private static final int MAX_FILENAME_LENGTH = 255;
    private static final Pattern UNSAFE_FILENAME = Pattern.compile( "[\\p{Cntrl}\\u0085\\u2028\\u2029/\\\\]" );

    private final ProjectRepository projects;
    private final ArtifactRepository artifacts;
    private final ProjectAccessPolicy access;
    private final ManuscriptCipher cipher;

    public ArtifactService(
            ProjectRepository projects,
            ArtifactRepository artifacts,
            ProjectAccessPolicy access,
            ManuscriptCipher cipher
    )
    {
        this.projects = projects;
        this.artifacts = artifacts;
        this.access = access;
        this.cipher = cipher;
    }

    public ArtifactResponse createRepository( UUID projectId, GitRepositoryRequest request, Caller caller )
    {
        Artifact artifact = newArtifact( projectId, ArtifactType.REPOSITORIES, caller );
        apply( artifact, request );
        return toResponse( artifacts.save( artifact ) );
    }

    public ArtifactResponse createManuscript( UUID projectId, ManuscriptRequest request, Caller caller )
    {
        Artifact artifact = newArtifact( projectId, ArtifactType.MANUSCRIPTS, caller );
        apply( artifact, request );
        return toResponse( artifacts.save( artifact ) );
    }

    public ArtifactResponse createVideo( UUID projectId, VideoRequest request, Caller caller )
    {
        Artifact artifact = newArtifact( projectId, ArtifactType.VIDEOS, caller );
        apply( artifact, request );
        return toResponse( artifacts.save( artifact ) );
    }

    /** C4: any authenticated caller may read artifact metadata. T1: paged at the database. */
    @Transactional(readOnly = true)
    public List<ArtifactResponse> getAll( UUID projectId, int page, int size )
    {
        activeProject( projectId );
        return artifacts.findAllByProject_IdAndDeletedOrderById( projectId, ACTIVE, PageRequest.of( page, size ) )
                .stream()
                .map( this::toResponse )
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ArtifactResponse> getByType( UUID projectId, ArtifactType type, int page, int size )
    {
        activeProject( projectId );
        return artifacts.findAllByProject_IdAndArtifactTypeAndDeletedOrderById(
                        projectId,
                        type,
                        ACTIVE,
                        PageRequest.of( page, size )
                ).stream()
                .map( this::toResponse )
                .toList();
    }

    @Transactional(readOnly = true)
    public ArtifactResponse getById( UUID projectId, ArtifactType type, UUID artifactId )
    {
        return toResponse( activeArtifact( projectId, type, artifactId ) );
    }

    public ArtifactResponse updateRepository( UUID projectId, UUID artifactId, GitRepositoryRequest request, Caller caller )
    {
        Artifact artifact = modifiableArtifact( projectId, ArtifactType.REPOSITORIES, artifactId, caller );
        apply( artifact, request );
        return toResponse( artifacts.save( artifact ) );
    }

    public ArtifactResponse updateManuscript( UUID projectId, UUID artifactId, ManuscriptRequest request, Caller caller )
    {
        Artifact artifact = modifiableArtifact( projectId, ArtifactType.MANUSCRIPTS, artifactId, caller );
        apply( artifact, request );
        return toResponse( artifacts.save( artifact ) );
    }

    public ArtifactResponse updateVideo( UUID projectId, UUID artifactId, VideoRequest request, Caller caller )
    {
        Artifact artifact = modifiableArtifact( projectId, ArtifactType.VIDEOS, artifactId, caller );
        apply( artifact, request );
        return toResponse( artifacts.save( artifact ) );
    }

    public void softDelete( UUID projectId, ArtifactType type, UUID artifactId, Caller caller )
    {
        Artifact artifact = modifiableArtifact( projectId, type, artifactId, caller );
        artifact.setDeleted( DELETED );
        artifacts.save( artifact );
    }

    /**
     * C6: the integrity hash is computed on the original bytes; only AES-256-GCM ciphertext is stored.
     * C8: file name and media type are validated; empty files are rejected.
     */
    @Transactional(rollbackFor = IOException.class)
    public FileUploadResult uploadFile( UUID projectId, UUID artifactId, MultipartFile upload, Caller caller )
            throws IOException
    {
        Artifact artifact = modifiableArtifact( projectId, ArtifactType.MANUSCRIPTS, artifactId, caller );
        String filename = validFilename( upload.getOriginalFilename() );
        String mediaType = validMediaType( upload.getContentType() );
        byte[] content = upload.getBytes();
        if ( content.length == 0 )
        {
            throw new InvalidUploadException();
        }
        String hash = sha256( content );
        byte[] encrypted = cipher.encrypt( content, artifact.getId() );
        ManuscriptFile currentFile = artifact.getManuscriptFile();
        boolean replacing = currentFile != null;
        if ( replacing )
        {
            currentFile.getFileContent().setContent( encrypted );
            currentFile.setSha256( hash );
            currentFile.setOriginalFilename( filename );
            currentFile.setMediaType( mediaType );
        }
        else
        {
            artifact.setManuscriptFile( new ManuscriptFile( artifact, encrypted, hash, filename, mediaType ) );
        }
        artifacts.save( artifact );
        ManuscriptFile savedFile = artifact.getManuscriptFile();
        return new FileUploadResult(
                replacing,
                new FileMetadataResponse( savedFile.getSha256(), savedFile.getOriginalFilename(), savedFile.getMediaType() )
        );
    }

    /** C4/C5/C6: decrypt only for members, admin, or a linked faculty_instructor; anyone else gets 404. */
    @Transactional(readOnly = true)
    public FileDownload getFile( UUID projectId, UUID artifactId, Caller caller )
    {
        Artifact artifact = activeManuscript( projectId, artifactId );
        access.requireDownload( artifact.getProject(), caller );
        ManuscriptFile file = artifact.getManuscriptFile();
        if ( file == null || file.getFileContent() == null )
        {
            throw new RecordNotFoundException();
        }
        byte[] content = cipher.decrypt( file.getFileContent().getContent(), artifact.getId() );
        return new FileDownload( content, file.getOriginalFilename(), file.getMediaType() );
    }

    public void deleteFile( UUID projectId, UUID artifactId, Caller caller )
    {
        Artifact artifact = modifiableArtifact( projectId, ArtifactType.MANUSCRIPTS, artifactId, caller );
        artifact.setManuscriptFile( null );
        artifacts.save( artifact );
    }

    /** C4/C5/C6: same rule as a single download; files are decrypted only after the check passes. */
    @Transactional(readOnly = true, rollbackFor = IOException.class)
    public byte[] downloadManuscriptsZip( UUID projectId, Caller caller ) throws IOException
    {
        access.requireDownload( activeProject( projectId ), caller );
        List<Artifact> manuscripts = artifacts.findAllByProject_IdAndArtifactTypeAndDeletedOrderById(
                projectId,
                ArtifactType.MANUSCRIPTS,
                ACTIVE
        );
        try (
                ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                ZipOutputStream zip = new ZipOutputStream( bytes )
        )
        {
            for ( Artifact manuscript : manuscripts )
            {
                ManuscriptFile file = manuscript.getManuscriptFile();
                if ( file != null )
                {
                    zip.putNextEntry( new ZipEntry( manuscript.getId() + "/" + file.getOriginalFilename() ) );
                    zip.write( cipher.decrypt( file.getFileContent().getContent(), manuscript.getId() ) );
                    zip.closeEntry();
                }
            }
            zip.finish();
            return bytes.toByteArray();
        }
    }

    private Artifact newArtifact( UUID projectId, ArtifactType type, Caller caller )
    {
        Project project = activeProject( projectId );
        access.requireModify( project, caller );
        return new Artifact( project, type, caller.subject() );
    }

    private Artifact modifiableArtifact( UUID projectId, ArtifactType type, UUID artifactId, Caller caller )
    {
        Artifact artifact = activeArtifact( projectId, type, artifactId );
        access.requireModify( artifact.getProject(), caller );
        return artifact;
    }

    private Project activeProject( UUID projectId )
    {
        return projects.findByIdAndDeleted( projectId, ACTIVE ).orElseThrow( RecordNotFoundException::new );
    }

    private Artifact activeManuscript( UUID projectId, UUID artifactId )
    {
        return activeArtifact( projectId, ArtifactType.MANUSCRIPTS, artifactId );
    }

    private Artifact activeArtifact( UUID projectId, ArtifactType type, UUID artifactId )
    {
        return artifacts.findByIdAndProject_IdAndArtifactTypeAndDeleted(
                artifactId,
                projectId,
                type,
                ACTIVE
        ).orElseThrow( RecordNotFoundException::new );
    }

    private static String validFilename( String filename )
    {
        if ( filename == null
                || filename.isBlank()
                || filename.length() > MAX_FILENAME_LENGTH
                || UNSAFE_FILENAME.matcher( filename ).find()
                || filename.equals( "." )
                || filename.equals( ".." ) )
        {
            throw new InvalidUploadException();
        }
        return filename;
    }

    private static String validMediaType( String contentType )
    {
        if ( contentType == null || contentType.length() > 255 )
        {
            throw new InvalidUploadException();
        }
        try
        {
            MediaType mediaType = MediaType.parseMediaType( contentType );
            String baseType = (mediaType.getType() + "/" + mediaType.getSubtype()).toLowerCase( Locale.ROOT );
            if ( !ValidationRules.MANUSCRIPT_MEDIA_TYPES.contains( baseType ) )
            {
                throw new InvalidUploadException();
            }
            return mediaType.toString();
        } catch ( InvalidMediaTypeException exception )
        {
            throw new InvalidUploadException();
        }
    }

    private void apply( Artifact artifact, GitRepositoryRequest request )
    {
        artifact.setRepoUrl( request.repoUrl() );
        artifact.setTargetBranch( request.targetBranch() );
        artifact.setPrimaryTechStack( request.primaryTechStack() );
        artifact.setTotalCommitCount( request.totalCommitCount() );
        artifact.setLatestCommitTimestamp( request.latestCommitTimestamp() );
    }

    private void apply( Artifact artifact, ManuscriptRequest request )
    {
        artifact.setTitle( request.title() );
        artifact.setAbstractText( request.abstractText() );
        artifact.setAuthors( request.authors() );
        artifact.setKeywords( request.keywords() );
        artifact.setYear( request.year() );
        PublisherRequest publisher = request.publisher();
        artifact.setPublisherName( publisher == null ? null : publisher.name() );
        artifact.setPublisherVenue( publisher == null ? null : publisher.venue() );
    }

    private void apply( Artifact artifact, VideoRequest request )
    {
        artifact.setVideoUrl( request.videoUrl() );
        artifact.setThumbnailUrl( request.thumbnailUrl() );
        artifact.setDurationMillis( request.durationMillis() );
        artifact.setDescription( request.description() );
    }

    private ArtifactResponse toResponse( Artifact artifact )
    {
        return switch ( artifact.getArtifactType() )
        {
            case REPOSITORIES -> new GitRepositoryResponse(
                    artifact.getId(),
                    artifact.getProject().getId(),
                    artifact.typePathToken(),
                    artifact.getRepoUrl(),
                    artifact.getTargetBranch(),
                    artifact.getPrimaryTechStack(),
                    artifact.getTotalCommitCount(),
                    artifact.getLatestCommitTimestamp()
            );
            case MANUSCRIPTS -> manuscriptResponse( artifact );
            case VIDEOS -> new VideoResponse(
                    artifact.getId(),
                    artifact.getProject().getId(),
                    artifact.typePathToken(),
                    artifact.getVideoUrl(),
                    artifact.getThumbnailUrl(),
                    artifact.getDurationMillis(),
                    artifact.getDescription()
            );
        };
    }

    private ManuscriptResponse manuscriptResponse( Artifact artifact )
    {
        PublisherResponse publisher = artifact.getPublisherName() == null && artifact.getPublisherVenue() == null
                ? null
                : new PublisherResponse( artifact.getPublisherName(), artifact.getPublisherVenue() );
        ManuscriptFile file = artifact.getManuscriptFile();
        FileMetadataResponse fileMetadata = file == null
                ? null
                : new FileMetadataResponse( file.getSha256(), file.getOriginalFilename(), file.getMediaType() );
        return new ManuscriptResponse(
                artifact.getId(),
                artifact.getProject().getId(),
                artifact.typePathToken(),
                artifact.getTitle(),
                artifact.getAbstractText(),
                artifact.getAuthors().stream().toList(),
                artifact.getKeywords().stream().toList(),
                artifact.getYear(),
                publisher,
                fileMetadata
        );
    }

    private String sha256( byte[] content )
    {
        try
        {
            return HexFormat.of().formatHex( MessageDigest.getInstance( "SHA-256" ).digest( content ) );
        } catch ( NoSuchAlgorithmException exception )
        {
            throw new IllegalStateException( exception );
        }
    }

    public record FileUploadResult( boolean replacing, FileMetadataResponse file )
    {
    }

    /** C8: the upload's name, media type or size is not acceptable (400). */
    public static final class InvalidUploadException extends RuntimeException
    {
        public InvalidUploadException()
        {
            super( "Invalid manuscript upload", null, false, false );
        }
    }

    public static final class FileDownload
    {
        private final byte[] content;
        private final String originalFilename;
        private final String mediaType;

        public FileDownload( byte[] content, String originalFilename, String mediaType )
        {
            this.content = content;
            this.originalFilename = originalFilename;
            this.mediaType = mediaType;
        }

        public byte[] content()
        {
            return content;
        }

        public String originalFilename()
        {
            return originalFilename;
        }

        public String mediaType()
        {
            return mediaType;
        }
    }
}
