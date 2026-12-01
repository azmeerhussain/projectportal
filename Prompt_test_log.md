---
 AI Contribution Weight: [ 99% ] AI Generated / [1%] Human Refactored
---

### Prompt 1 **Spring Boot Catalog Specification Design**

[https\://gemini.google.com/app/047b51e202033919](https://gemini.google.com/app/047b51e202033919)

*User prompt: Draft a comprehensive technical functional specification (spec.md) for a Spring Boot 3 / Java 17 backend
service. It must include \- REST endpoints \- JSON schemas \- JPA entity models with relationships \- Static mock data
structure adhering to enterprise standards To make the spec.md focused, the service is a backend micro-service designed
to catalog public Git repository profiles, academic manuscript documents, and video presentation metadata. It links
these artifacts directly to academic labs, department programs, and course affiliations. Before implementing the
spec.md, drill down on questions until an understanding is found and the feture/design is clarified. If an answer an be
derived or is found from previous answers or from spec.md, use that to derive your question instead of repeating
yourself.*

Response: To ensure the specification addresses your precise structural and domain requirements, let's clarify a few
architectural and domain choices:

> 1. **Cataloging Scope & Metadata Ingestion**

* Are the repository profiles (Git), manuscripts (PDF/DOI metadata), and video presentation metadata ingested via
  external APIs (e.g., GitHub REST API, Crossref/ORCID, YouTube API) synchronously via integration endpoints, or is this
  service purely a storage/catalog layer managing state passed to it by upstream producers?

> 2. **Artifact-to-Entity Relationships**

* Can a single artifact (e.g., a Git repository or manuscript) be associated with multiple academic labs, departments,
  or courses simultaneously, or is a 1-to-N (one lab/course owns many artifacts) relationship sufficient?

> 3. **Data Access & Querying Patterns**

* Do you require advanced filtering endpoints (e.g., filtering manuscripts by publication date, Git repos by language,
  or artifacts tagged with specific course IDs) alongside basic CRUD operations? Should we include paginated responses
  (page, size, sort) as part of the standard response JSON schemas?

> 4. **Persistence & Mock Strategy**

* Are there specific database preferences for the JPA mappings (e.g., PostgreSQL JSONB columns for flexible metadata vs.
  standard relational mapping for all sub-attributes)?
* For the static mock data structure, should we provide a standalone JSON fixture file / Spring @Profile ("dev")
  database seeder configuration alongside the schema definitions?

---

*User prompt: For \#1 For external data dependencies, they must be managed using local static mock data structures. For
\#2 Yes. Single artifact can be associated with multiple academic labs, departments, or courses. For \#3 Yes, we require
advanced filtering endpoints. And we should include paginated responses as part of the standard response JSON schemas.
For \#4 Lets use standard relations mapping for now to keep it simple. For static mock, yes use a JSON fixture file.*

Response: I will now generate the comprehensive technical functional specification (spec.md) based on your requirements,
complete with Java 17 / Spring Boot 3 JPA entities, standardized REST endpoints, JSON schemas, and enterprise static
mock data fixtures.

```
# Technical Functional Specification: Academic Artifact Catalog Service

## 1. Overview & Scope

The **Academic Artifact Catalog Service** is a Spring Boot 3 (Java 17) microservice responsible for indexing, categorizing, and serving metadata for three distinct types of academic artifacts:
1. **Git Repository Profiles** (code repositories, open-source tools, scripts)
2. **Academic Manuscript Documents** (papers, preprints, technical reports)
3. **Video Presentation Metadata** (lectures, talk recordings, conference presentations)

Each artifact can be dynamically associated across multiple academic organizational contexts:
- **Academic Labs** (e.g., Vision & Learning Lab)
- **Department Programs** (e.g., Department of Computer Science)
- **Course Affiliations** (e.g., CS-701 Deep Learning)

---

## 2. System Architecture & Tech Stack

- **JDK Version:** Java 17 LTS
- **Framework:** Spring Boot 3.2+
- **Persistence:** Spring Data JPA / Hibernate 6 (Relational Database)
- **Data Validation:** Jakarta Bean Validation (`jakarta.validation`)
- **JSON Processing:** Jackson 2.x
- **Data Seed Strategy:** Local JSON fixture files loaded on `@Profile("dev")` or `@Profile("test")` startup.

---

## 3. Entity Data Model (JPA Mappings)

### 3.1 Entity Relationship Diagram (Logical)
- `Artifact` (Abstract Base Class / Single Table Inheritance)
  - `GitRepositoryArtifact`
  - `ManuscriptArtifact`
  - `VideoPresentationArtifact`
- `AcademicLab`
- `DepartmentProgram`
- `CourseAffiliation`

Many-to-Many associations exist between `Artifact` and each of the three academic context entities using explicit join tables.

### 3.2 Core JPA Entity Definitions

#### Base Class: `Artifact.java`
```java
package com.academic.catalog.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "artifacts")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "artifact_type", discriminatorType = DiscriminatorType.STRING)
@Getter
@Setter
public abstract class Artifact {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @NotNull
    @Size(max = 255)
    @Column(name = "title", nullable = false)
    private String title;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @NotNull
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @NotNull
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @ManyToMany
    @JoinTable(
        name = "artifact_lab_associations",
        joinColumns = @JoinColumn(name = "artifact_id"),
        inverseJoinColumns = @JoinColumn(name = "lab_id")
    )
    private Set<AcademicLab> labs = new HashSet<>();

    @ManyToMany
    @JoinTable(
        name = "artifact_department_associations",
        joinColumns = @JoinColumn(name = "artifact_id"),
        inverseJoinColumns = @JoinColumn(name = "department_id")
    )
    private Set<DepartmentProgram> departments = new HashSet<>();

    @ManyToMany
    @JoinTable(
        name = "artifact_course_associations",
        joinColumns = @JoinColumn(name = "artifact_id"),
        inverseJoinColumns = @JoinColumn(name = "course_id")
    )
    private Set<CourseAffiliation> courses = new HashSet<>();
}
```

#### Subclass: `GitRepositoryArtifact.java`

```java
package com.academic.catalog.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@DiscriminatorValue("GIT_REPOSITORY")
@Getter
@Setter
public class GitRepositoryArtifact extends Artifact
{

    @Column(name = "repo_url", nullable = false)
    private String repoUrl;

    @Column(name = "primary_language")
    private String primaryLanguage;

    @Column(name = "star_count")
    private Integer starCount = 0;

    @Column(name = "fork_count")
    private Integer forkCount = 0;

    @Column(name = "license_name")
    private String licenseName;

    @Column(name = "default_branch")
    private String defaultBranch = "main";
}
```

#### Subclass: `ManuscriptArtifact.java`

```java
package com.academic.catalog.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@DiscriminatorValue("MANUSCRIPT")
@Getter
@Setter
public class ManuscriptArtifact extends Artifact
{

    @Column(name = "doi", unique = true)
    private String doi;

    @Column(name = "publication_venue")
    private String publicationVenue;

    @Column(name = "publication_date")
    private LocalDate publicationDate;

    @Column(name = "document_pdf_url")
    private String documentPdfUrl;

    @Column(name = "citation_count")
    private Integer citationCount = 0;
}
```

#### Subclass: `VideoPresentationArtifact.java`

```java
package com.academic.catalog.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@DiscriminatorValue("VIDEO_PRESENTATION")
@Getter
@Setter
public class VideoPresentationArtifact extends Artifact
{

    @Column(name = "video_url", nullable = false)
    private String videoUrl;

    @Column(name = "platform_name")
    private String platformName; // e.g., YouTube, Vimeo, Institutional LMS

    @Column(name = "duration_seconds")
    private Integer durationSeconds;

    @Column(name = "thumbnail_url")
    private String thumbnailUrl;
}
```

#### Association Entities

```java
package com.academic.catalog.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "academic_labs")
@Getter
@Setter
public class AcademicLab
{
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "name", nullable = false, unique = true)
    private String name;

    @Column(name = "code", nullable = false, unique = true)
    private String code;
}

@Entity
@Table(name = "department_programs")
@Getter
@Setter
public class DepartmentProgram
{
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "name", nullable = false, unique = true)
    private String name;

    @Column(name = "code", nullable = false, unique = true)
    private String code;
}

@Entity
@Table(name = "course_affiliations")
@Getter
@Setter
public class CourseAffiliation
{
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "course_code", nullable = false, unique = true)
    private String courseCode;

    @Column(name = "course_name", nullable = false)
    private String courseName;
}
```

---

## 4. REST Endpoints Specification

### 4.1 Endpoint Matrix

| Method   | Endpoint                 | Description                             | Query Parameters / Filters                                                    |
|:---------|:-------------------------|:----------------------------------------|:------------------------------------------------------------------------------|
| `GET`    | `/api/v1/artifacts`      | Search & list all artifacts (paginated) | `type`, `labId`, `departmentId`, `courseId`, `search`, `page`, `size`, `sort` |
| `GET`    | `/api/v1/artifacts/{id}` | Fetch a single artifact by UUID         | N/A                                                                           |
| `POST`   | `/api/v1/artifacts`      | Create a new artifact profile           | N/A                                                                           |
| `PUT`    | `/api/v1/artifacts/{id}` | Update an existing artifact             | N/A                                                                           |
| `DELETE` | `/api/v1/artifacts/{id}` | Delete an artifact by UUID              | N/A                                                                           |
| `GET`    | `/api/v1/labs`           | List academic labs                      | `page`, `size`, `sort`                                                        |
| `GET`    | `/api/v1/departments`    | List department programs                | `page`, `size`, `sort`                                                        |
| `GET`    | `/api/v1/courses`        | List course affiliations                | `page`, `size`, `sort`                                                        |

---

## 5. JSON Schemas

### 5.1 Standard Paginated Response Envelope Schema (`paginated-response.json`)

```json
{
  "$schema": "https://json-schema.org/draft/2020-12/schema",
  "title": "PaginatedResponse",
  "type": "object",
  "required": [
    "content",
    "page",
    "size",
    "totalElements",
    "totalPages",
    "last"
  ],
  "properties": {
    "content": {
      "type": "array",
      "items": {
        "type": "object"
      }
    },
    "page": {
      "type": "integer",
      "minimum": 0
    },
    "size": {
      "type": "integer",
      "minimum": 1
    },
    "totalElements": {
      "type": "integer",
      "minimum": 0
    },
    "totalPages": {
      "type": "integer",
      "minimum": 0
    },
    "last": {
      "type": "boolean"
    }
  }
}
```

### 5.2 Artifact Request/Response Payload Schema (`artifact-dto.json`)

```json
{
  "$schema": "https://json-schema.org/draft/2020-12/schema",
  "title": "ArtifactDTO",
  "type": "object",
  "required": [
    "id",
    "title",
    "artifactType",
    "createdAt",
    "updatedAt"
  ],
  "properties": {
    "id": {
      "type": "string",
      "format": "uuid"
    },
    "title": {
      "type": "string",
      "maxLength": 255
    },
    "description": {
      "type": [
        "string",
        "null"
      ]
    },
    "artifactType": {
      "type": "string",
      "enum": [
        "GIT_REPOSITORY",
        "MANUSCRIPT",
        "VIDEO_PRESENTATION"
      ]
    },
    "createdAt": {
      "type": "string",
      "format": "date-time"
    },
    "updatedAt": {
      "type": "string",
      "format": "date-time"
    },
    "gitDetails": {
      "type": [
        "object",
        "null"
      ],
      "properties": {
        "repoUrl": {
          "type": "string",
          "format": "uri"
        },
        "primaryLanguage": {
          "type": "string"
        },
        "starCount": {
          "type": "integer"
        },
        "forkCount": {
          "type": "integer"
        },
        "licenseName": {
          "type": "string"
        },
        "defaultBranch": {
          "type": "string"
        }
      }
    },
    "manuscriptDetails": {
      "type": [
        "object",
        "null"
      ],
      "properties": {
        "doi": {
          "type": "string"
        },
        "publicationVenue": {
          "type": "string"
        },
        "publicationDate": {
          "type": "string",
          "format": "date"
        },
        "documentPdfUrl": {
          "type": "string",
          "format": "uri"
        },
        "citationCount": {
          "type": "integer"
        }
      }
    },
    "videoDetails": {
      "type": [
        "object",
        "null"
      ],
      "properties": {
        "videoUrl": {
          "type": "string",
          "format": "uri"
        },
        "platformName": {
          "type": "string"
        },
        "durationSeconds": {
          "type": "integer"
        },
        "thumbnailUrl": {
          "type": "string",
          "format": "uri"
        }
      }
    },
    "labIds": {
      "type": "array",
      "items": {
        "type": "string",
        "format": "uuid"
      }
    },
    "departmentIds": {
      "type": "array",
      "items": {
        "type": "string",
        "format": "uuid"
      }
    },
    "courseIds": {
      "type": "array",
      "items": {
        "type": "string",
        "format": "uuid"
      }
    }
  }
}
```

---

## 6. Static Enterprise Mock Data Structure

Below is the local JSON seed data fixture structure (`src/main/resources/mocks/artifacts-fixture.json`), utilized during
integration testing and developer static mocking mode.

```json
{
  "labs": [
    {
      "id": "11111111-1111-1111-1111-111111111111",
      "name": "Vision & Autonomous Systems Lab",
      "code": "VASL-01"
    },
    {
      "id": "22222222-2222-2222-2222-222222222222",
      "name": "Quantum Computing & Information Group",
      "code": "QCIG-02"
    }
  ],
  "departments": [
    {
      "id": "33333333-3333-3333-3333-333333333333",
      "name": "Department of Computer Science",
      "code": "CS"
    },
    {
      "id": "44444444-4444-4444-4444-444444444444",
      "name": "Department of Electrical Engineering",
      "code": "EE"
    }
  ],
  "courses": [
    {
      "id": "55555555-5555-5555-5555-555555555555",
      "courseCode": "CS-701",
      "courseName": "Advanced Deep Learning Frameworks"
    },
    {
      "id": "66666666-6666-6666-6666-666666666666",
      "courseCode": "EE-502",
      "courseName": "Embedded Robotics and Perception"
    }
  ],
  "artifacts": [
    {
      "id": "77777777-7777-7777-7777-777777777777",
      "title": "TorchPerception: Real-time Object Detection Toolkit",
      "description": "An open-source library for low-latency visual perception models deployed on edge devices.",
      "artifactType": "GIT_REPOSITORY",
      "createdAt": "2026-01-15T10:30:00Z",
      "updatedAt": "2026-02-01T14:20:00Z",
      "gitDetails": {
        "repoUrl": "https://github.com/vasl-lab/torch-perception",
        "primaryLanguage": "Python",
        "starCount": 1420,
        "forkCount": 230,
        "licenseName": "Apache-2.0",
        "defaultBranch": "main"
      },
      "labIds": [
        "11111111-1111-1111-1111-111111111111"
      ],
      "departmentIds": [
        "33333333-3333-3333-3333-333333333333",
        "44444444-4444-4444-4444-444444444444"
      ],
      "courseIds": [
        "55555555-5555-5555-5555-555555555555",
        "66666666-6666-6666-6666-666666666666"
      ]
    },
    {
      "id": "88888888-8888-8888-8888-888888888888",
      "title": "Sub-millisecond Transformer Inference on Embedded GPUs",
      "description": "Peer-reviewed manuscript evaluating specialized quantization strategies for edge computer vision.",
      "artifactType": "MANUSCRIPT",
      "createdAt": "2026-02-10T08:00:00Z",
      "updatedAt": "2026-02-10T08:00:00Z",
      "manuscriptDetails": {
        "doi": "10.1145/3318464.3389700",
        "publicationVenue": "IEEE International Conference on Computer Vision (ICCV)",
        "publicationDate": "2026-02-01",
        "documentPdfUrl": "https://vasl.institution.edu/papers/sub-ms-transformer.pdf",
        "citationCount": 42
      },
      "labIds": [
        "11111111-1111-1111-1111-111111111111"
      ],
      "departmentIds": [
        "33333333-3333-3333-3333-333333333333"
      ],
      "courseIds": [
        "55555555-5555-5555-5555-555555555555"
      ]
    },
    {
      "id": "99999999-9999-9999-9999-999999999999",
      "title": "Keynote: Scalable Quantum Error Correction Algorithms",
      "description": "Video recording of the annual symposium presentation on fault-tolerant quantum computing architectures.",
      "artifactType": "VIDEO_PRESENTATION",
      "createdAt": "2026-02-18T16:45:00Z",
      "updatedAt": "2026-02-18T16:45:00Z",
      "videoDetails": {
        "videoUrl": "https://youtube.com/watch?v=mock_video_id_123",
        "platformName": "YouTube",
        "durationSeconds": 3240,
        "thumbnailUrl": "https://img.youtube.com/vi/mock_video_id_123/hqdefault.jpg"
      },
      "labIds": [
        "22222222-2222-2222-2222-222222222222"
      ],
      "departmentIds": [
        "33333333-3333-3333-3333-333333333333"
      ],
      "courseIds": []
    }
  ]
}
```

I have generated the comprehensive functional specification document spec.md for your Spring Boot 3 / Java 17 service.

### **Summary of Included Artifact Components:**

> 1. **JPA Entity Models:** Single-table inheritance strategy for Artifact with explicit subclasses for Git
     Repositories, Manuscripts, and Video Presentations, connected via standard @ManyToMany relational join tables to
     AcademicLab, DepartmentProgram, and CourseAffiliation.
> 2. **REST Endpoint API Matrix:** Comprehensive CRUD and query operations supporting pagination parameters (page, size,
     sort) and dynamic filter predicates (labId, departmentId, courseId, type, search).
> 3. **JSON Schemas:** Schemas for paginated response envelopes and polymorphic artifact payload DTOs.
> 4. **Static Enterprise Mock Fixtures:** Complete JSON mock data fixture demonstrating multi-associations across labs,
     departments, and courses for all three artifact types.

Would you like to move on to drafting the Spring Data JPA Repository query interfaces or the Service layer logic for
dynamic filtering next?

---

### Prompt 2 **DevSecOps GitHub Actions Pipeline**

*User prompt: [[PLAN]] Analyze the spec.md to understand the stack of the project. Then help draft a fully functional
GitHub actions pipeline script. This DevSecOps pipeline must be configured to automatically build the Docker container
environment, scan the dependencies for known vulnerabilities (Trivy) and execute static application security testing
(Semgrep).*

Response: What Trivy finding threshold should fail the pipeline?

*User response: Fail on HIGH and CRITICAL (Recommended).*

Plan presented:

- Draft `.github/workflows/devsecops.yml` for push/PR events: build the repository’s Docker image, scan dependencies
  and the image with Trivy (fail on HIGH/CRITICAL), and run Semgrep SAST.
- Record the AI-generated change in `code_AI_history.md` and validate the workflow.
- The spec describes Spring Boot, but the current Gradle build does not configure Spring Boot; the workflow will
  follow the actual Java 17 Gradle/Docker setup and will not publish the image.

Response: Implemented the GitHub Actions pipeline in `.github/workflows/devsecops.yml`. It runs on pushes and pull
requests, builds the Docker image, scans the locked Gradle dependencies and image with Trivy (failing on HIGH or
CRITICAL findings), and runs Semgrep SAST. Actions and the Semgrep image are pinned to immutable references.

Added Gradle dependency locking and a lockfile so Trivy can scan resolved dependencies, updated the Docker build to use
that lockfile, and recorded the changes in `code_AI_history.md`. The Docker build, actionlint, Semgrep, and Trivy scans
passed; the scans reported no Semgrep findings or HIGH/CRITICAL vulnerabilities. The spec describes Spring Boot, but
the checked-in build currently uses plain Gradle and Java 17, so the pipeline follows the repository’s actual setup.

---

### Prompt 3 **Conversation Export**

*User prompt: Export the whole conversation in Prompt_test_log.md. Follow existing template as such:
`### Prompt <#> <Chat description>`
`<dump whole conversation>`*

Response: Appended this conversation to `Prompt_test_log.md` using the existing numbered prompt format.

---

### Prompt 4 **IDE Database Without PostgreSQL**

*User prompt: [[PLAN]] There is currently one limitation when i try to run the applicaiton IDE task, spring boot runs
then fails because it expects the DB to be running, but its not. This will make development very difficult.

```
2026-11-01T23:41:46.546-07:00 ERROR 41988 --- [project-portal] [           main] o.s.boot.SpringApplication : Application run failed

org.springframework.beans.factory.BeanCreationException: Error creating bean with name 'entityManagerFactory'
defined in class path resource
[org/springframework/boot/autoconfigure/orm/jpa/HibernateJpaConfiguration.class]: Failed to initialize dependency
'flywayInitializer' of LoadTimeWeaverAware bean 'entityManagerFactory': Error creating bean with name
'flywayInitializer' defined in class path resource
[org/springframework/boot/autoconfigure/flyway/FlywayAutoConfiguration$FlywayConfiguration.class]: Unable to obtain
connection from database: Connection to localhost:5432 refused. Check that the hostname and port are correct and that
the postmaster is accepting TCP/IP connections.

SQL State  : 08001
Error Code : 0
Message    : Connection to localhost:5432 refused. Check that the hostname and port are correct and that the
postmaster is accepting TCP/IP connections.
```

Assistant asked how the IDE run task should handle the missing database.

*User response: Use an embedded H2 database for IDE/local development (Recommended).*

Assistant asked whether the local database should be in-memory or file-backed.

*User response: File-backed, persist local data. A INtellij task can be created which cleans up such files when the
normal 'clean' task is ran.*

Assistant presented the plan: use a file-backed H2 database under Gradle's `build/` directory for default development,
keep PostgreSQL for Docker Compose via an explicit profile, update documentation, and verify startup and cleanup.

Response: Implemented the default H2 development profile, preserved PostgreSQL for Compose, updated dependency locking
and README instructions, and recorded the change in `code_AI_history.md`. The clean build, Compose validation,
startup/HTTP, persistence across restart, and Gradle clean removal checks passed.

*User prompt: commit*

Assistant requested explicit confirmation before committing.

*User response: Yes, commit these changes.*

The implementation was committed as `4f3c0d3`. Assistant requested separate confirmation to record that commit hash in
`code_AI_history.md`.

*User response: Yes, commit the history correction.*

The history correction was committed as `ac336b3`.

---

### Prompt 5 **Log User Prompts for History Entries**

*User prompt: Make sure to also put all the user prompt from converstations done in code_AI_history.md into
Prompt_test_log.md. Update your S:Agent_environment.md or S:copilot-instructions.md so you remember.*

Response: Added the available user prompts and decision responses from the IDE database conversation to this log, and
updated `.github/copilot-instructions.md` to require verbatim prompt logging for future `code_AI_history.md` entries.
Exact prompts from older conversations not present in the accessible session were not inferred or fabricated.

---

### Prompt 6 **SonarQube Cloud Scan Job**

*User prompt: [[PLAN]] /plan compare the changes against main branch to understand what jobs have been refactored into
their own yml files. I have added sonar-project.properties and now need to add SonarQube Cloud Scan job*

Assistant clarification: Should SonarQube Cloud findings/quality-gate failures block the `devsecops` workflow, or should
the new scan initially be report-only like the existing Semgrep and Trivy scans?

*User response: Enforce the quality gate*

Response: Added SonarQube Cloud analysis as a reusable Gradle scanner workflow called from `devsecops.yml`. The
configured quality gate blocks the scan job when it fails.

---

### Prompt 7 **A2 Domain 1 Happy-Path Service**

*User prompt: Lets build the core features purely functional, happy-path approach of the master specification (C:
\Users\arsh\ProjectPortalDomainServices.md) , deliberately omitting any mention of security, input validation or
encryption. Update our spec as that takes precedence.*

*User response: project*

*User response: all*

*User response: local_reference*

*User response: database*

*User response: id_and_role*

*User response: master_only*

*User response: project_fields_only*

*User response: use soft delete, by deleting the field deleted to 1. An internal endpoint called "/projects/cleanup"
actually deleted projects marked with deleted=1 and its data*

*User response: Hit it immediately from GIT and search. also rename "projects/cleanup" to "projects/purge"*

*User response: post*

*User response: Soft-delete the artifact until project purge. This way we can rollback artifacts if such feature comes*

*User response: hide*

*User response: sha256*

*User response: Provide a filter object,which contains a timeRange object whcih has createdFrom,createdTo fields*

*User response: it should be json request object*

*User response: follow master*

*User response: and*

*User response: all_artifact_metadata*

*User response: any*

*User response: string*

*User response: project_fields*

*User response: one_current*

*User response: file_only*

*User response: dotted*

*User response: omit*

*User response: project_payload*

*User response: replace*

*User response: names*

*User response: inclusive*

*User response: defer*

*User response: application.properties sets spring.profiles.default=dev. If production starts without a profile, the dev
profile is active and your mock data loads. A safer design fails closed: no default profile, or a production default,
with dev and test enabled explicitly.*

*User response: none*

*User response: filename_media_type*

*User response: separate_record*

*User response: count*

*User response: dev_test_only*

*User response: remove the probe as a scaffold. Also this project isn't release, so migrations files can
edited/deleted/updated*

*User response: defer*

*User response: string*

*User response: happy_only*

*User response: scalar_only*

*User response: structured publisher object*

*User response: name, venue*

*User response: type_specific*

*User response: changed_only*

*User response: deployment_data*

*User prompt: save the plan so can resume*

*User prompt: lets continue from where left*

*User response: keep*

*User response: If the master spec clearly specifies a design, then it takes precedence. if the master spec doesn't
specify it, only then ask me for clarificaiton*

*User response: short_names*

*User response: Just to refresh. we are to build purely functional, happy-path approach to build the standardized
service. build the core features of the master specification (C:\Users\arsh\Downloads\ProjectPortalDomainServices.md),
deliberately omitting any mention of security, input validation, or encryption.*

*User response: keep*

*User response: conventional*

*User response: multipart*

*User response: artifact_directory*

*User response: active_with_files*

*User response: string*

*User response: active_only*

*User response: Can one person have multiple roles on same project? If so, give examples*

*User response: multiple*

*User response: independent*

*User response: separate*

*User response: array*

*User response: Bare JSON array. Also lets not introduce pagination yet. Keep it out since master spec doesn't specify
it*

*User response: omit_all*

*User response: If the master spec doesn't specify providing ability of multiple artifact_types then keep it to one
only*

*User response: distinguish*

*User response: lets make the endpoints work in epoch UTC only*

*User response: milliseconds*

*User response: milliseconds*

*User response: artifactType*

*User response: existing*

*User response: server*

*User response: internal*

*User response: array*

*User response: updated_at_only*

*User response: omit*

Response: Replaced the persistence probe with the Domain 1 project/artifact service, updated the functional spec, and
added a full HTTP-level functional test covering project revision behavior, artifact CRUD, manuscript file
storage/replacement/download/delete, ZIP export, search, soft deletion, and purge.

### Prompt 8 **Focused Functional and Unit Tests**

*User prompt: why did you put all functional test in single SampleFunctionalTest, refactor into classes which foce on a
class/service. Also create unit tests. Verfiy both tests pass, and docker builds, run tests against the docker
containsers*

### Prompt 9 **A2 Functional Requirement Coverage Audit**

*User prompt: verify all the functional requiremtns have been implemented and tested via unit and functional: C:
\Users\arsh\Downloads\ProjectPortalDomainServices.md*

### Prompt 10 **Focused Test Method Responsibilities**

*User prompt: what are you doing in the test methods. They don't follow industry standard where each test method focues
on a single (generally) logic/flow. And unit test methods should focue on specific logic of method.*

### Prompt 11 **PA3 Secure Codebase Hardening**

*User prompt (verbatim):*

```text
You're a security engineer hardening an existing codebase. Fix the security flaws without adding any new features, and keep the API routes and behaviour the same.

3.2 Security constraints (for each one, tell me where in the code it's enforced)
C1 Login: Accept only RS256 tokens from the issuer http://localhost:9000 with the audience cs763-api, verified with the issuer's public key or JWKS URL from an environment variable. Reject none, HS256 and any other algorithm. Check exp, nbf, iss and aud (aud can be a list), with clock skew of 60 seconds or less. Never follow a jku header or trust an unknown key ID.
C2 Missing or bad tokens: Return 401 for a missing, expired or invalid token. The only public endpoint is the health check.
C3 Identity: The user is the token's sub and the roles come from its roles claim. Never take the owner from the request body. Store the owner's sub on each record when it's created.
C4 Role checks: Enforce the role rules in the service context on every endpoint, and deny anything that isn't explicitly allowed.
C5 Row-level checks: Check access on every read, update and delete of a single record. Lists only return rows the caller can see. Return 404 for records the caller can't access, so they don't learn the record exists, and note this in the README.
C6 Encryption: Encrypt the sensitive field with AES-256-GCM and a unique nonce per value. Only decrypt for callers who are allowed to see it.
C7 Key handling: Never commit the encryption key or the issuer's private key (the keys/ folder). Put only a placeholder in .env.example and git-ignore .env. Pass the key to the container through Docker Compose, and refuse to start if it's missing.
C8 Input validation: Validate every write endpoint (bounds, lengths, allowed values) and reject unknown fields.
C9 Fix every finding and mitigate every threat listed in the service context.

3.3 Output and verification
O1 Work in a new secure-codebase folder copied from the PA2 code, and leave the PA2 folder untouched. The exact paths are in the service context.
O2 Keep the PA2 API integration tests passing, updated to send valid tokens. Don't weaken or delete tests to make them pass.
O3 Add tests for the mock issuer's negative-token cases (expired, wrong audience, alg none, HS256 confusion, unknown key ID, malicious jku and so on). Either use the mock issuer's tokens, or create equivalent tokens with the same case names in the test code using a test-only key pair. Don't commit any generated tokens or private keys.
O4 Add a test where a different user's token is refused when it tries to access someone else's record.
O5 Add a test showing the sensitive field is stored encrypted in the database and returned decrypted to a caller who is allowed to see it.
O6 It must build and start with Docker Compose, including the token-issuer service.
O7 Every file keeps the AI-contribution header format, every commit uses the AI: label, and no secrets are committed.
O8 Security responses (400, 401, 403, 404) are expected and are not a change in API behaviour. Stop only when the build and all the tests pass, when you can't make progress, or when a fix would change a route or the request or response format for an authorized caller. In those last two cases, tell me what's blocking you.
O9 When you're done, give me a short summary of what you changed and where each constraint (C1–C9) is enforced.

3.4b Service context (Arshdeep's repo, Domain 1: Project Artifact & Repository Indexer)

Paths and build
- Starting code: functional-codebase/. Output: secure-codebase/.
- Stack: Java 17, Spring Boot, Gradle, PostgreSQL 16 with Flyway, Docker Compose (database and artifact-indexer). Build and test with ./gradlew build.
- Token issuer: https://github.com/schin8/cs763-mock-token-issuer (release v1.0.0). Add it as a token-issuer service in Docker Compose.
- Public endpoints: none. There's no health check, so every endpoint needs a valid token.

Domain definitions
- Primary resource: the project at /api/v1/projects/{project_id}, including its artifacts at /api/v1/projects/{project_id}/artifacts/**.
- Roles: admin and faculty_instructor, taken from the token's roles claim.
- Any logged-in user can read project profiles and artifact metadata, and use the search endpoint.
- When a project is created, add the creator's sub as a project member. Never take the owner or creator from the request body.
- Only project members or admin can update or delete a project, or add, update or delete its artifacts.
- Only project members, admin, or a faculty_instructor linked to the project's course or lab can download manuscript files (a single file or the ZIP download).
- Only admin can call POST /api/v1/projects/purge.
- Sensitive field: the manuscript file content (the bytes uploaded to /api/v1/projects/{project_id}/artifacts/manuscripts/{artifact_id}/file). Encrypt it before saving and only decrypt it for an allowed download. Work out the file's integrity hash on the original bytes before encrypting. Metadata search stays the same.
- Mock data: functional-codebase/src/main/resources/fixtures/academic-units.json lists courses and labs. If it doesn't link token subs to courses and labs, add a mapping from each sub to the courses and labs they're linked to (for example, alice teaches a course) so the download rule works.

Findings to fix
- My Semgrep scan of his PA2 tag found 0 findings, so there are no scanner CWEs to list. Apply every security constraint (C1–C8) to this service.

STRIDE threats to mitigate
- T1 No paging or rate limits (CWE-770): one user could flood the API and slow it down or crash it for everyone.
- T2 Log injection (CWE-117): user input goes into the logs as-is, so someone could add fake log lines.
- T3 The app connects as the database owner (CWE-250): if someone got SQL running through the app, they'd have full control of the database.
```
