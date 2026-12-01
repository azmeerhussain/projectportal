---
 AI Contribution Weight: [ 100% ] AI Generated / [0%] Human Refactored
---

## AI AGENT BUILD: PA3 secure codebase hardening

- Working-tree change (uncommitted) on branch `pa3-peer`; new folder `secure-codebase/` copied from
  `functional-codebase/` (PA2), which was not modified.
- Scope: PA3 constraints C1–C9 and STRIDE threats T1–T3 for Domain 1 (Project Artifact & Repository Indexer). No new
  features; routes and request/response formats are unchanged for authorized callers.
- Agent-authored hunks:
  - C1/C2/C3: Spring Security resource server (`config/SecurityConfig.java`), RS256-only key selector requiring a
    known `kid` and refusing `jku`/`jwk`/`x5u`/`x5c` (`security/StrictJwsKeySelector.java`), decoder and claim
    validators for `exp`/`nbf`/`iss`/`aud`/`sub` with 30 s skew (`security/JwtDecoderFactory.java`), caller identity from
    `sub` and the `roles` claim (`security/Caller.java`, `security/CallerArgumentResolver.java`, `config/WebConfig.java`).
  - C3/C4/C5: `created_by` columns (`V3__add_record_owner.sql`, `Project.java`, `Artifact.java`), creator added as a
    member, route allow-list with deny-all fallthrough, row rules in `featureservice/ProjectAccessPolicy.java` and the
    feature services, 404 for denied records (`RecordNotFoundException`, `controller/ApiExceptionHandler.java`),
    sub-to-course/lab mapping (`fixtures/academic-units.json`, `featureservice/InstructorDirectory.java`).
  - C6/C7: AES-256-GCM manuscript encryption (`security/ManuscriptCipher.java`, `ArtifactService.java`), required key
    with startup refusal, `.env.example`, `.gitignore` secret patterns, Compose `:?` required variables.
  - C8: bean validation on all request records (`api/*.java`, `api/ValidationRules.java`), global unknown-field
    rejection, validated JSON update path, upload filename/media-type/part checks.
  - T1: per-sub rate limit (`security/RateLimitFilter.java`), JSON body cap (`security/RequestBodyLimitFilter.java`),
    multipart limits, optional `page`/`size` paging (`PagingDefaults.java`, `ArtifactRepository.java`).
  - T2: `security/LogSanitizer.java`, CR/LF-neutralising log patterns, exception messages no longer echo input.
  - T3: one-shot Flyway `db-migrate` container as schema owner, DML-only app role (`db/init/01-create-app-role.sh`,
    `db/flyway-callbacks/afterMigrate.sql`), API runs with `FLYWAY_ENABLED=false` and app-role credentials only.
  - O6: `token-issuer` service built from `https://github.com/schin8/cs763-mock-token-issuer.git#v1.0.0`.
  - Tests: PA2 functional tests now send tokens (`.with( TestTokens.as( ... ) )` added, assertions unchanged; purge uses
    an admin token); PA2 unit tests updated for new constructor/method parameters and now assert stored bytes are
    ciphertext that decrypts to the original. New tests: `TokenValidationFunctionalTest`, `AuthorizationFunctionalTest`,
    `ManuscriptEncryptionFunctionalTest`, `InputValidationFunctionalTest`, `RateLimitFunctionalTest`,
    `LogInjectionFunctionalTest`, `StartupRefusalFunctionalTest`, `ManuscriptCipherTest`, `LogSanitizerTest`,
    `JwtDecoderFactoryTest`, `ProjectAccessPolicyTest`. Test keys and tokens are generated in memory per run.
  - Dependencies: `spring-boot-starter-security`, `-oauth2-resource-server`, `-validation`, `spring-security-test`;
    `gradle.lockfile` regenerated with `dependencies --write-locks`.
- `README.md` was substantially rewritten by the agent; the three retained human lines (project description and
  lockfile guidance) keep human attribution. `.gitignore` baseline lines have no recorded provenance and are counted
  as human.
- Per-file snapshots (secure-codebase):
  - File: `secure-codebase/.env.example` — Agent lines: 16; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/.gitignore` — Agent lines: 9; Human lines: 39; Agent: 19%; Human: 81%
  - File: `secure-codebase/README.md` — Agent lines: 90; Human lines: 3; Agent: 97%; Human: 3%
  - File: `secure-codebase/build.gradle` — Agent lines: 79; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/db/flyway-callbacks/afterMigrate.sql` — Agent lines: 5; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/db/init/01-create-app-role.sh` — Agent lines: 21; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/docker-compose.yml` — Agent lines: 86; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/functionaltest/java/com/bu/service/ArtifactFunctionalTest.java` — Agent lines: 323; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/functionaltest/java/com/bu/service/AuthorizationFunctionalTest.java` — Agent lines: 262; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/functionaltest/java/com/bu/service/FunctionalTestSupport.java` — Agent lines: 48; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/functionaltest/java/com/bu/service/InputValidationFunctionalTest.java` — Agent lines: 241; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/functionaltest/java/com/bu/service/LogInjectionFunctionalTest.java` — Agent lines: 26; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/functionaltest/java/com/bu/service/ManuscriptEncryptionFunctionalTest.java` — Agent lines: 127; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/functionaltest/java/com/bu/service/ManuscriptFileFunctionalTest.java` — Agent lines: 251; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/functionaltest/java/com/bu/service/ProjectFunctionalTest.java` — Agent lines: 231; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/functionaltest/java/com/bu/service/RateLimitFunctionalTest.java` — Agent lines: 37; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/functionaltest/java/com/bu/service/StartupRefusalFunctionalTest.java` — Agent lines: 45; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/functionaltest/java/com/bu/service/TestSecurityInitializer.java` — Agent lines: 34; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/functionaltest/java/com/bu/service/TestTokens.java` — Agent lines: 208; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/functionaltest/java/com/bu/service/TokenValidationFunctionalTest.java` — Agent lines: 135; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/functionaltest/resources/META-INF/spring.factories` — Agent lines: 2; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/functionaltest/resources/application-test.properties` — Agent lines: 6; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/main/java/com/bu/config/SecurityConfig.java` — Agent lines: 117; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/main/java/com/bu/config/WebConfig.java` — Agent lines: 17; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/main/java/com/bu/repository/ArtifactRepository.java` — Agent lines: 31; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/main/java/com/bu/security/Caller.java` — Agent lines: 24; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/main/java/com/bu/security/CallerArgumentResolver.java` — Agent lines: 48; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/main/java/com/bu/security/JwtDecoderFactory.java` — Agent lines: 162; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/main/java/com/bu/security/LogSanitizer.java` — Agent lines: 23; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/main/java/com/bu/security/ManuscriptCipher.java` — Agent lines: 100; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/main/java/com/bu/security/RateLimitFilter.java` — Agent lines: 86; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/main/java/com/bu/security/RequestBodyLimitFilter.java` — Agent lines: 116; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/main/java/com/bu/security/StrictJwsKeySelector.java` — Agent lines: 48; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/main/java/com/bu/service/repositoryindexer/api/ArtifactApi.java` — Agent lines: 111; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/main/java/com/bu/service/repositoryindexer/api/ProjectApi.java` — Agent lines: 61; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/main/java/com/bu/service/repositoryindexer/api/ValidationRules.java` — Agent lines: 30; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/main/java/com/bu/service/repositoryindexer/config/AcademicUnitFixtureLoader.java` — Agent lines: 64; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/main/java/com/bu/service/repositoryindexer/controller/ApiExceptionHandler.java` — Agent lines: 78; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/main/java/com/bu/service/repositoryindexer/controller/ArtifactController.java` — Agent lines: 243; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/main/java/com/bu/service/repositoryindexer/controller/PagingDefaults.java` — Agent lines: 11; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/main/java/com/bu/service/repositoryindexer/controller/ProjectController.java` — Agent lines: 94; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/main/java/com/bu/service/repositoryindexer/entity/Artifact.java` — Agent lines: 97; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/main/java/com/bu/service/repositoryindexer/entity/ArtifactType.java` — Agent lines: 46; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/main/java/com/bu/service/repositoryindexer/entity/Project.java` — Agent lines: 70; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/main/java/com/bu/service/repositoryindexer/featureservice/ArtifactService.java` — Agent lines: 399; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/main/java/com/bu/service/repositoryindexer/featureservice/InstructorDirectory.java` — Agent lines: 55; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/main/java/com/bu/service/repositoryindexer/featureservice/ProjectAccessPolicy.java` — Agent lines: 88; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/main/java/com/bu/service/repositoryindexer/featureservice/ProjectService.java` — Agent lines: 224; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/main/java/com/bu/service/repositoryindexer/featureservice/RecordNotFoundException.java` — Agent lines: 11; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/main/resources/application.properties` — Agent lines: 40; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/main/resources/db/migration/V3__add_record_owner.sql` — Agent lines: 6; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/main/resources/fixtures/academic-units.json` — Agent lines: 63; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/test/java/com/bu/security/JwtDecoderFactoryTest.java` — Agent lines: 39; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/test/java/com/bu/security/LogSanitizerTest.java` — Agent lines: 18; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/test/java/com/bu/security/ManuscriptCipherTest.java` — Agent lines: 56; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/test/java/com/bu/service/repositoryindexer/featureservice/ArtifactServiceTest.java` — Agent lines: 155; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/test/java/com/bu/service/repositoryindexer/featureservice/ProjectAccessPolicyTest.java` — Agent lines: 72; Human lines: 0; Agent: 100%; Human: 0%
  - File: `secure-codebase/src/test/java/com/bu/service/repositoryindexer/featureservice/ProjectServiceTest.java` — Agent lines: 143; Human lines: 0; Agent: 100%; Human: 0%
- Verification: `./gradlew build --no-daemon` in `azul/zulu-openjdk:17` passed (25 unit tests, 135 functional tests,
  0 failures, 0 skipped). `docker compose up --build` started database, db-migrate (V1–V3 + afterMigrate grants),
  token-issuer and artifact-indexer. Against the live issuer, all 17 `/negative` tokens were accepted/rejected as
  labelled; a different user's token got 404 on update/delete/download/ZIP and 403 on purge; stored manuscript bytes
  in PostgreSQL were ciphertext; the app role could not create, alter, drop or truncate tables or read
  `flyway_schema_history`.

## AI AGENT BUILD: SonarQube Cloud Scan

- Working-tree change (uncommitted).
- Compared the workflow refactor with `master` (the repository's main branch): Semgrep and build/Trivy were
  extracted into callable workflows. Added a reusable SonarQube Cloud scan workflow, called it from `devsecops.yml`,
  and configured the Gradle SonarScanner plugin to load project settings from `sonar-project.properties`.
- The scan checks out full history, sets up Azul Zulu Java 17, and runs `./gradlew build sonar --no-daemon` with
  `SONAR_TOKEN`. `sonar.qualitygate.wait=true` makes a failing SonarQube Cloud quality gate fail the scan job.
- Agent-authored hunks: SonarScanner plugin/property loading in `build.gradle`, Sonar workflow and its caller in
  `.github/workflows/devsecops.yml`, and the quality-gate setting in `sonar-project.properties`. The pre-existing
  Sonar organization setting was already valid and was retained. No Java application source files changed.
- Per-file snapshots:
  - File: `.github/workflows/devsecops.yml` — Agent lines: 14; Human lines: 4; Agent: 78%; Human: 22%
  - File: `.github/workflows/job-sonarqube.yml` — Agent lines: 26; Human lines: 0; Agent: 100%; Human: 0%
  - File: `sonar-project.properties` — Agent lines: 1; Human lines: 2; Agent: 33%; Human: 67%
- Verification: both workflow files parsed as YAML and the reusable-workflow call, required secret, and Gradle scan
  command were checked. `.\gradlew.bat build sonar --dry-run --no-daemon` and `.\gradlew.bat build --no-daemon`
  passed with Azul Zulu Java 17; `git diff --check` passed. The remote scan and quality-gate response were not run
  locally because the Sonar token is available as a GitHub secret.

## AI AGENT BUILD: User prompt history logging

- Working-tree change (uncommitted).
- Appended the available exact user prompts and clarification/commit responses from the IDE database conversation to
  `Prompt_test_log.md`. Added a rule to `.github/copilot-instructions.md` requiring future `code_AI_history.md` task
  entries to retain all exact user prompts and choice responses in order in the prompt log.
- Changed documentation hunks in `Prompt_test_log.md`, `.github/copilot-instructions.md`, and this history entry were
  agent-authored. Older conversations' exact prompts were not available in this session and were not reconstructed.
- No source code files changed.
- Verification: `git diff --check` passed; the appended prompt entries and instruction rule were reviewed.

## AI AGENT BUILD: IDE database without PostgreSQL

- Implementation commit: `4f3c0d3` (`AI AGENT BUILD: IDE database without PostgreSQL`).
- Configured the default `dev` profile to use a persistent H2 database under `build/dev-db/`, moved H2 onto the
  application runtime classpath, and explicitly selected the existing PostgreSQL datasource profile in Docker Compose.
- Documented IDE startup, local database persistence/cleanup, and direct PostgreSQL usage in `README.md`.
- Changed hunks in `src/main/resources/application.properties`, `src/main/resources/application-dev.properties`,
  `build.gradle`, `docker-compose.yml`, `README.md`, `gradle.lockfile`, and this history entry were agent-authored;
  unchanged lines retain their prior attribution.
- No Java source files changed; no source-file contribution headers or source-line snapshots were required.
- Verification: `.\gradlew.bat clean build --no-daemon` passed; `docker compose config --quiet` passed; default-profile
  `bootRun` started with H2 and responded over HTTP without PostgreSQL; an inserted record was retrieved after an
  application restart; `.\gradlew.bat clean --no-daemon` removed the H2 database files.

## AI AGENT BUILD: Jackson pretty-print startup fix

- Commit: `9fe3c66cac586954501bf6dd6c683c5dce2896fb` (`AI AGENT BUILD: Spring properties configuration`).
- Removed the unsupported `spring.jackson.generator.write-end-of-line-after-value` setting from the user's
  `application.properties`; retained their `spring.jackson.serialization.indent-output=true` setting. No functional test
  edits.
- Converted the H2 Spring test profile from `application-test.yml` to equivalent `application-test.properties`;
  non-Spring YAML remains unchanged.
- Changed hunk: the deleted unsupported generator property was agent-modified; the remaining properties and existing
  formatting configuration are unchanged.
- Verification: `./gradlew clean build --no-daemon` passed in the Azul Java 17 container;
  `docker compose config --quiet` passed.

## AI AGENT BUILD: Minimal Spring Boot persistence proof

- Commit: `37981213caf0c20b8eb6f19ad97768d1f14c69e3` (`AI AGENT BUILD: Minimal Spring Boot persistence proof`).
- Replaced the console demo with Spring Boot startup and a minimal one-value JPA record, repository, service, and
  controller. Added a Flyway migration, PostgreSQL runtime configuration, H2 functional-test configuration, executable
  Boot JAR packaging, and a single HTTP save/fetch functional test. Updated Docker Compose, the Dockerfile, Gradle
  dependency locks, and README usage notes.
- Changed source hunks: implementation and test logic below was added by the agent, replacing the original demo/sample
  tests. The user subsequently renamed the test classes to match their `Sample*Test.java` filenames; those two class
  declaration lines are human-authored. Formatting-only edits are excluded from attribution.
- Per-file snapshots:
  - File: `src/main/java/com/bu/Application.java` — Agent lines: 9; Human lines: 0; Agent: 100%; Human: 0%
  - File: `src/main/java/com/bu/model/PersistenceRecord.java` — Agent lines: 32; Human lines: 0; Agent: 100%; Human:
    0%
  - File: `src/main/java/com/bu/repository/PersistenceRecordRepository.java` — Agent lines: 6; Human lines: 0; Agent:
    100%; Human: 0%
  - File: `src/main/java/com/bu/service/persistenceprobe/featureservice/PersistenceRecordService.java` — Agent lines:
    24; Human lines: 0; Agent: 100%; Human: 0%
  - File: `src/main/java/com/bu/service/persistenceprobe/controller/PersistenceRecordController.java` — Agent lines:
    44; Human lines: 0; Agent: 100%; Human: 0%
  - File: `src/test/java/com/bu/SampleUnitTest.java` — Agent lines: 25; Human lines: 1; Agent: 96%; Human: 4%
  - File: `src/functionaltest/java/com/bu/service/SampleFunctionalTest.java` — Agent lines: 36; Human lines: 1; Agent:
    97%; Human: 3%
  - File: `src/main/resources/db/migration/V1__create_persistence_records.sql` — Agent lines: 4; Human lines: 0;
    Agent: 100%; Human: 0%
- Verification: `./gradlew clean build --no-daemon` passed in the Azul Java 17 container;
  `docker compose config --quiet` and `docker compose build` succeeded. A temporary PostgreSQL 16 container smoke test
  also started the built app, applied the Flyway migration, and passed HTTP save/fetch; the temporary containers and
  network were removed afterward.
- Human modifications: none reported.

## AI AGENT BUILD: Deferred artifact vertical slice

- Version: retained in Git stash `4250b77d6eb061e58a2db53fea61febcd65a8e0b` (`stash@{0}`), not in the active working
  tree.
- Before the scope was reduced, implemented a Git repository artifact entity/API slice with JPA inheritance, DTOs,
  service, controller, H2 test, and related PostgreSQL/Flyway configuration. The user requested a one-field persistence
  proof for this release; this implementation is preserved for possible later use.
- Changed source hunks: all current source hunks in the stashed files below were agent-authored; no human modifications
  were reported.
- Stashed per-file snapshots:
  - File: `src/main/java/com/bu/Application.java` — Agent lines: 9; Human lines: 0; Agent: 100%; Human: 0%
  - File: `src/main/java/com/bu/model/Artifact.java` — Agent lines: 72; Human lines: 0; Agent: 100%; Human: 0%
  - File: `src/main/java/com/bu/repository/GitRepositoryArtifactRepository.java` — Agent lines: 6; Human lines: 0;
    Agent: 100%; Human: 0%
  - File: `src/main/java/com/bu/service/repositoryindexer/api/GitRepositoryArtifactRequest.java` — Agent lines: 14;
    Human lines: 0; Agent: 100%; Human: 0%
  - File: `src/main/java/com/bu/service/repositoryindexer/api/GitRepositoryArtifactResponse.java` — Agent lines: 17;
    Human lines: 0; Agent: 100%; Human: 0%
  - File: `src/main/java/com/bu/service/repositoryindexer/controller/GitRepositoryArtifactController.java` — Agent
    lines: 38; Human lines: 0; Agent: 100%; Human: 0%
  - File: `src/main/java/com/bu/service/repositoryindexer/entity/GitRepositoryArtifact.java` — Agent lines: 63; Human
    lines: 0; Agent: 100%; Human: 0%
  - File: `src/main/java/com/bu/service/repositoryindexer/featureservice/GitRepositoryArtifactService.java` — Agent
    lines: 55; Human lines: 0; Agent: 100%; Human: 0%
  - File: `src/test/java/com/bu/UnitTest.java` — Agent lines: 46; Human lines: 0; Agent: 100%; Human: 0%
  - File: `src/functionaltest/java/com/bu/service/FunctionalTest.java` — Agent lines: 51; Human lines: 0; Agent: 100%;
    Human: 0%
  - File: `src/main/resources/db/migration/V1__create_artifacts.sql` — Agent lines: 14; Human lines: 0; Agent: 100%;
    Human: 0%
- Verification before shelving: the Gradle clean build and functional test passed. The final validation for this release
  is recorded in the minimal persistence entry above.
- Human modifications: none reported.

## AI AGENT BUILD: Spec attribution correction

- Updated `spec.md` attribution header to reflect that the current file is baseline human-authored documentation rather
  than AI-generated content, matching the repository's contribution accounting guidance for files without a retained
  AI-authored history.
- Per-file snapshot: `File: spec.md — Agent lines: 0; Human lines: 0; Agent: 0%; Human: 100%`.
- Human modifications: none reported for this header correction.

## AI AGENT BUILD: DevSecOps workflow non-blocking

- Commit: `cb6ee8d` (`AI AGENT BUILD: DevSecOps attribution and non-blocking workflow`).
- Updated `.github/workflows/devsecops.yml` so the Semgrep SAST and Trivy scan steps continue on findings instead of
  failing the GitHub Actions job, while still logging results and preserving scan coverage.
- Verification: the workflow YAML parsed successfully with PyYAML after installing the missing dependency in the
  environment.
- Human modifications: the user committed Trivy `exit-code: '0'` settings to make dependency and image findings
  non-blocking. The workflow attribution header was updated to 80% Agent Generated / 20% Human Refactored to reflect the
  final contributions.

## AI AGENT BUILD: DevSecOps GitHub Actions pipeline

- Added `.github/workflows/devsecops.yml` to build the Docker image on pushes and pull requests, scan Gradle
  dependencies and the built image with Trivy (failing on HIGH and CRITICAL findings), and run Semgrep SAST. Third-party
  actions and the Semgrep image are pinned to immutable references.
- Enabled Gradle dependency locking in `build.gradle` and committed the lockfile consumed by the Docker build and Trivy.
- Verification: Docker image build succeeded; actionlint passed; Semgrep reported zero findings; Trivy dependency and
  image scans reported zero HIGH/CRITICAL vulnerabilities.
- Human modifications: none reported for this change.

## AI AGENT BUILD: Azul Java 17 toolchain

- Updated `build.gradle` to require the Azul vendor's Java 17 toolchain for compilation and tests.
- Updated `Agent_environment.md` to prominently identify Azul Zulu JDK 17 as the user's installed Java runtime and
  configured build toolchain.
- Human modifications: none reported for this change.

## AI AGENT BUILD: Domain 1 project and artifact service

- Working-tree change (uncommitted).
- Replaced the single-value persistence probe with the master-spec project lifecycle and nested repository, manuscript,
  video, academic-unit, manuscript-file, search, soft-delete, and purge APIs. Added local `dev`/`test` academic-unit
  fixtures, epoch-millisecond timestamps, database-backed manuscript file data, and an HTTP-level functional test.
- Updated `spec.md` to the master design and the user's clarified happy-path decisions. Updated the README and removed
  the implicit `dev` profile. Preserved Flyway V1 and added V2 to replace the probe table with the Domain 1 schema,
  avoiding a V1 checksum change for existing local databases. Removed the unused validation starter and its lock
  entries.
- Agent-authored source hunks: all new Domain 1 API, entity, repository, controller, service, and fixture-loader code;
  all new lines in the functional test except its retained class declaration; and the V2 migration. Removed the
  persistence probe source files and its unit test. The unchanged V1 migration and `Application.java` were not modified.
- Follow-up working-tree hunk in `ArtifactService.java`: added explicit checked-`IOException` rollback behavior for
  manuscript upload and ZIP download, and changed the file-download wrapper from a record to a class to avoid record
  array-identity equality semantics. These lines are agent-authored.
- Per-file snapshots (contribution header excluded; retained substantive logical lines):
  - File: `src/main/java/com/bu/service/repositoryindexer/entity/Artifact.java` — Agent lines: 89; Human lines: 0;
    Agent: 100%; Human: 0%
  - File: `src/main/java/com/bu/service/repositoryindexer/entity/ArtifactType.java` — Agent lines: 27; Human lines: 0;
    Agent: 100%; Human: 0%
  - File: `src/main/java/com/bu/service/repositoryindexer/entity/AcademicUnit.java` — Agent lines: 52; Human lines: 0;
    Agent: 100%; Human: 0%
  - File: `src/main/java/com/bu/service/repositoryindexer/entity/Project.java` — Agent lines: 62; Human lines: 0;
    Agent: 100%; Human: 0%
  - File: `src/main/java/com/bu/service/repositoryindexer/entity/ProjectMember.java` — Agent lines: 38; Human lines:
    0; Agent: 100%; Human: 0%
  - File: `src/main/java/com/bu/service/repositoryindexer/entity/ManuscriptFile.java` — Agent lines: 46; Human lines:
    0; Agent: 100%; Human: 0%
  - File: `src/main/java/com/bu/service/repositoryindexer/entity/ManuscriptFileData.java` — Agent lines: 36; Human
    lines: 0; Agent: 100%; Human: 0%
  - File: `src/main/java/com/bu/service/repositoryindexer/api/ProjectApi.java` — Agent lines: 42; Human lines: 0;
    Agent: 100%; Human: 0%
  - File: `src/main/java/com/bu/service/repositoryindexer/api/ArtifactApi.java` — Agent lines: 93; Human lines: 0;
    Agent: 100%; Human: 0%
  - File: `src/main/java/com/bu/service/repositoryindexer/api/AcademicUnitApi.java` — Agent lines: 14; Human lines: 0;
    Agent: 100%; Human: 0%
  - File: `src/main/java/com/bu/service/repositoryindexer/controller/ProjectController.java` — Agent lines: 75; Human
    lines: 0; Agent: 100%; Human: 0%
  - File: `src/main/java/com/bu/service/repositoryindexer/controller/ArtifactController.java` — Agent lines: 186;
    Human lines: 0; Agent: 100%; Human: 0%
  - File: `src/main/java/com/bu/service/repositoryindexer/controller/AcademicUnitController.java` — Agent lines: 33;
    Human lines: 0; Agent: 100%; Human: 0%
  - File: `src/main/java/com/bu/service/repositoryindexer/featureservice/ProjectService.java` — Agent lines: 195;
    Human lines: 0; Agent: 100%; Human: 0%
  - File: `src/main/java/com/bu/service/repositoryindexer/featureservice/ArtifactService.java` — Agent lines: 305;
    Human lines: 0; Agent: 100%; Human: 0%
  - File: `src/main/java/com/bu/service/repositoryindexer/featureservice/AcademicUnitService.java` — Agent lines: 36;
    Human lines: 0; Agent: 100%; Human: 0%
  - File: `src/main/java/com/bu/service/repositoryindexer/config/AcademicUnitFixtureLoader.java` — Agent lines: 59;
    Human lines: 0; Agent: 100%; Human: 0%
  - File: `src/main/java/com/bu/repository/ProjectRepository.java` — Agent lines: 11; Human lines: 0; Agent: 100%;
    Human: 0%
  - File: `src/main/java/com/bu/repository/ArtifactRepository.java` — Agent lines: 23; Human lines: 0; Agent: 100%;
    Human: 0%
  - File: `src/main/java/com/bu/repository/AcademicUnitRepository.java` — Agent lines: 10; Human lines: 0; Agent:
    100%; Human: 0%
  - File: `src/functionaltest/java/com/bu/service/SampleFunctionalTest.java` — Agent lines: 328; Human lines: 1;
    Agent: 100%; Human: 0%
  - File: `src/main/resources/db/migration/V2__create_project_artifact_catalog.sql` — Agent lines: 71; Human lines: 0;
    Agent: 100%; Human: 0%
- Deleted source snapshots:
  - File: `src/main/java/com/bu/model/PersistenceRecord.java` — Agent lines: 0; Human lines: 0; Agent: 0%; Human: 100%
  - File: `src/main/java/com/bu/repository/PersistenceRecordRepository.java` — Agent lines: 0; Human lines: 0; Agent:
    0%; Human: 100%
  - File: `src/main/java/com/bu/service/persistenceprobe/controller/PersistenceRecordController.java` — Agent lines:
    0; Human lines: 0; Agent: 0%; Human: 100%
  - File: `src/main/java/com/bu/service/persistenceprobe/featureservice/PersistenceRecordService.java` — Agent lines:
    0; Human lines: 0; Agent: 0%; Human: 100%
  - File: `src/test/java/com/bu/SampleUnitTest.java` — Agent lines: 0; Human lines: 0; Agent: 0%; Human: 100%
- `Prompt_test_log.md` now contains Prompt 7 with the available exact user request and clarification/choice responses.
- Verification status: IntelliJ diagnostics reported no compile errors in the implementation and functional test; a
  non-blocking inspection warning remains on the array-valued file-download content. Direct Gradle execution was blocked
  because the command runner required interactive approval and no user response was available; the alternate test-runner
  attempt failed before execution because its model was unsupported. The build and functional test therefore remain
  unverified.
- Human modifications: none reported.

## AI AGENT BUILD: Focused A2 test suites and container verification

- Working-tree change (uncommitted).
- Replaced the monolithic `SampleFunctionalTest` with project lifecycle/search, artifact CRUD, and manuscript-file
  functional test classes plus a small shared fixture helper. Added direct `ProjectService` tests for revision behavior
  and `ArtifactService` tests for manuscript file creation, replacement, and deletion.
- Functional GET tests exposed a lazy-initialization failure for manuscript authors/keywords. `ArtifactService` now
  copies both collections inside its transaction before returning the response.
- Updated the Docker builder to run `check bootJar`, removed Compose's fixed application container name so test stacks
  can be isolated by Compose project, and regenerated Gradle locks to remove stale compile-classpath scopes.
- Agent-authored hunks: all new test/helper source, deletion of the previous functional test, the `ArtifactService`
  response mapping change, and the Dockerfile/Compose changes. The lockfile was regenerated by Gradle. No human edits.
- Per-file source snapshots (contribution header excluded; retained substantive logical lines):
  - File: `src/main/java/com/bu/service/repositoryindexer/featureservice/ArtifactService.java` — Agent lines: 306; Human
    lines: 0; Agent: 100%; Human: 0%
  - File: `src/functionaltest/java/com/bu/service/FunctionalTestSupport.java` — Agent lines: 42; Human lines: 0; Agent:
    100%; Human: 0%
  - File: `src/functionaltest/java/com/bu/service/ProjectFunctionalTest.java` — Agent lines: 121; Human lines: 0; Agent:
    100%; Human: 0%
  - File: `src/functionaltest/java/com/bu/service/ArtifactFunctionalTest.java` — Agent lines: 190; Human lines: 0;
    Agent: 100%; Human: 0%
  - File: `src/functionaltest/java/com/bu/service/ManuscriptFileFunctionalTest.java` — Agent lines: 157; Human lines: 0;
    Agent: 100%; Human: 0%
  - File: `src/test/java/com/bu/service/repositoryindexer/featureservice/ProjectServiceTest.java` — Agent lines: 66;
    Human lines: 0; Agent: 100%; Human: 0%
  - File: `src/test/java/com/bu/service/repositoryindexer/featureservice/ArtifactServiceTest.java` — Agent lines: 98;
    Human lines: 0; Agent: 100%; Human: 0%
- Deleted source snapshot:
  - File: `src/functionaltest/java/com/bu/service/SampleFunctionalTest.java` — Agent lines: 0; Human lines: 0; Agent:
    0%; Human: 100%
- Verification: Docker image build ran `check bootJar` successfully (3 functional and 4 unit tests). A Compose
  PostgreSQL
  smoke test created and read project/artifact/manuscript data, uploaded/downloaded file bytes, restarted the app
  container, and confirmed the project, artifact, and file persisted. The isolated test containers and volume were
  removed. `git diff --check` and Compose config validation passed.
- User prompt recorded verbatim in `Prompt_test_log.md` as Prompt 8.

## AI AGENT BUILD: Agent environment draft

- Updated `Agent_environment.md` to document the current Copilot runtime and version, Auto model-selection mode,
  available tool interfaces, workspace path, macOS/Darwin x86_64 host, OpenJDK 23.0.1, and Git/curl versions.
- Details not exposed by the session, including the underlying model, provider, access policies, and host resource
  limits, remain marked TBD.
- Human modifications: none, as confirmed by the user.
- Verification reported in the originating chat: `git diff --check` passed.

## AI AGENT BUILD: A2 master requirement test coverage

- Working-tree change (uncommitted).
- Audited the master Domain 1 requirements against `spec.md`, both REST controllers, services, and test suites. Expanded
  functional tests to cover project response fields and unit associations, both optional time bounds, purge of a project
  with an artifact, every artifact type's create/list/read/update/delete/search path, and ZIP contents for multiple
  active files, manuscripts without files, deleted manuscripts, and empty archives.
- Expanded manuscript checks for the current SHA-256, filename, media type, download headers, and downloaded bytes.
  Added a `ProjectService` unit test for case-insensitive keyword matching, inclusive/independent time bounds, ANDed
  academic filters, artifact-type filtering, and response associations.
- Agent-authored hunks: all additions to `ProjectFunctionalTest.java`, `ArtifactFunctionalTest.java`,
  `ManuscriptFileFunctionalTest.java`, and `ProjectServiceTest.java`. Headers remain 100% agent-generated.
- Per-file source snapshots (contribution header excluded; retained substantive logical lines):
  - File: `src/functionaltest/java/com/bu/service/ProjectFunctionalTest.java` — Agent lines: 174; Human lines: 0; Agent:
    100%; Human: 0%
  - File: `src/functionaltest/java/com/bu/service/ArtifactFunctionalTest.java` — Agent lines: 249; Human lines: 0;
    Agent: 100%; Human: 0%
  - File: `src/functionaltest/java/com/bu/service/ManuscriptFileFunctionalTest.java` — Agent lines: 254; Human lines: 0;
    Agent: 100%; Human: 0%
  - File: `src/test/java/com/bu/service/repositoryindexer/featureservice/ProjectServiceTest.java` — Agent lines: 107;
    Human lines: 0; Agent: 100%; Human: 0%
- Verification: Docker image build completed `check bootJar` successfully. The suite contains 3 HTTP functional tests
  and 5 unit tests. `git diff --check` passed; Compose configuration validated. User prompt recorded verbatim as Prompt
  9.

## AI AGENT BUILD: Focused A2 test behaviors

- Working-tree change (uncommitted).
- Refactored broad functional methods into focused behaviors: project create/read, academic-unit listings, association
  and scalar updates, separate time-bound searches, combined search criteria, soft deletion, and purge; CRUD operations
  for each artifact type; artifact listing and search; and manuscript-file create, replace, download, delete, ZIP
  selection, and empty ZIP cases.
- Split the combined `ProjectService.search` unit test into keyword, academic-unit, artifact-type, lower/upper time
  bound, and one-sided time-range tests. Split manuscript-file upload unit coverage into create and replace cases.
- Agent-authored hunks: all changes in the five test source files below. Contribution headers remain 100%
  agent-generated.
- Per-file source snapshots (contribution header excluded; retained substantive logical lines):
  - File: `src/functionaltest/java/com/bu/service/ProjectFunctionalTest.java` — Agent lines: 242; Human lines: 0; Agent:
    100%; Human: 0%
  - File: `src/functionaltest/java/com/bu/service/ArtifactFunctionalTest.java` — Agent lines: 345; Human lines: 0;
    Agent: 100%; Human: 0%
  - File: `src/functionaltest/java/com/bu/service/ManuscriptFileFunctionalTest.java` — Agent lines: 251; Human lines: 0;
    Agent: 100%; Human: 0%
  - File: `src/test/java/com/bu/service/repositoryindexer/featureservice/ProjectServiceTest.java` — Agent lines: 146;
    Human lines: 0; Agent: 100%; Human: 0%
  - File: `src/test/java/com/bu/service/repositoryindexer/featureservice/ArtifactServiceTest.java` — Agent lines: 136;
    Human lines: 0; Agent: 100%; Human: 0%
- Verification: Docker `check bootJar` passed with 33 functional and 12 unit test methods. An initial run caught an
  incorrect expected SHA-256 literal in the replacement unit test; after correcting the digest, the full build passed.
  `git diff --check` and Compose configuration validation passed. User prompt recorded verbatim as Prompt 10.

## AI AGENT BUILD: Submission assets

- Working-tree change (uncommitted).
- Created `functional-codebase/` as a standalone snapshot of the Domain 1 happy-path implementation generated for
  Prompt 7. The snapshot includes production and test sources, migrations, runtime/build configuration, and Docker
  files. Removed only the copied IntelliJ module metadata. No endpoint or runtime behavior was changed; the added
  comments record stack, contribution, and pending human verification.
- Recorded this task's exact user prompt and clarification/choice responses in Prompt 11 of `Prompt_test_log.md`.
- Agent-authored hunks: all snapshot headers, report and journal content, and this history entry. The snapshot source
  was copied from AI-authored source files; no human code edits were introduced.
- Per-file snapshots (contribution/provenance headers excluded; code comments counted only when substantive):
  - File: `functional-codebase/src/functionaltest/java/com/bu/service/ArtifactFunctionalTest.java` — Agent lines: 326;
    Human lines: 0; Agent: 100%; Human: 0%
  - File: `functional-codebase/src/functionaltest/java/com/bu/service/FunctionalTestSupport.java` — Agent lines: 42;
    Human lines: 0; Agent: 100%; Human: 0%
  - File: `functional-codebase/src/functionaltest/java/com/bu/service/ManuscriptFileFunctionalTest.java` — Agent lines:
    243; Human lines: 0; Agent: 100%; Human: 0%
  - File: `functional-codebase/src/functionaltest/java/com/bu/service/ProjectFunctionalTest.java` — Agent lines: 229;
    Human lines: 0; Agent: 100%; Human: 0%
  - File: `functional-codebase/src/main/java/com/bu/Application.java` — Agent lines: 11; Human lines: 0; Agent: 100%;
    Human: 0%
  - File: `functional-codebase/src/main/java/com/bu/repository/AcademicUnitRepository.java` — Agent lines: 10; Human
    lines: 0; Agent: 100%; Human: 0%
  - File: `functional-codebase/src/main/java/com/bu/repository/ArtifactRepository.java` — Agent lines: 23; Human lines:
    0; Agent: 100%; Human: 0%
  - File: `functional-codebase/src/main/java/com/bu/repository/ProjectRepository.java` — Agent lines: 11; Human lines:
    0; Agent: 100%; Human: 0%
  - File: `functional-codebase/src/main/java/com/bu/service/repositoryindexer/api/AcademicUnitApi.java` — Agent lines:
    14; Human lines: 0; Agent: 100%; Human: 0%
  - File: `functional-codebase/src/main/java/com/bu/service/repositoryindexer/api/ArtifactApi.java` — Agent lines: 93;
    Human lines: 0; Agent: 100%; Human: 0%
  - File: `functional-codebase/src/main/java/com/bu/service/repositoryindexer/api/ProjectApi.java` — Agent lines: 42;
    Human lines: 0; Agent: 100%; Human: 0%
  - File: `functional-codebase/src/main/java/com/bu/service/repositoryindexer/config/AcademicUnitFixtureLoader.java` —
    Agent lines: 59; Human lines: 0; Agent: 100%; Human: 0%
  - File: `functional-codebase/src/main/java/com/bu/service/repositoryindexer/controller/AcademicUnitController.java` —
    Agent lines: 33; Human lines: 0; Agent: 100%; Human: 0%
  - File: `functional-codebase/src/main/java/com/bu/service/repositoryindexer/controller/ArtifactController.java` —
    Agent lines: 186; Human lines: 0; Agent: 100%; Human: 0%
  - File: `functional-codebase/src/main/java/com/bu/service/repositoryindexer/controller/ProjectController.java` — Agent
    lines: 75; Human lines: 0; Agent: 100%; Human: 0%
  - File: `functional-codebase/src/main/java/com/bu/service/repositoryindexer/entity/AcademicUnit.java` — Agent lines:
    52; Human lines: 0; Agent: 100%; Human: 0%
  - File: `functional-codebase/src/main/java/com/bu/service/repositoryindexer/entity/Artifact.java` — Agent lines: 89;
    Human lines: 0; Agent: 100%; Human: 0%
  - File: `functional-codebase/src/main/java/com/bu/service/repositoryindexer/entity/ArtifactType.java` — Agent lines:
    27; Human lines: 0; Agent: 100%; Human: 0%
  - File: `functional-codebase/src/main/java/com/bu/service/repositoryindexer/entity/ManuscriptFile.java` — Agent lines:
    46; Human lines: 0; Agent: 100%; Human: 0%
  - File: `functional-codebase/src/main/java/com/bu/service/repositoryindexer/entity/ManuscriptFileData.java` — Agent
    lines: 36; Human lines: 0; Agent: 100%; Human: 0%
  - File: `functional-codebase/src/main/java/com/bu/service/repositoryindexer/entity/Project.java` — Agent lines: 62;
    Human lines: 0; Agent: 100%; Human: 0%
  - File: `functional-codebase/src/main/java/com/bu/service/repositoryindexer/entity/ProjectMember.java` — Agent lines:
    38; Human lines: 0; Agent: 100%; Human: 0%
  - File: `functional-codebase/src/main/java/com/bu/service/repositoryindexer/featureservice/AcademicUnitService.java` —
    Agent lines: 36; Human lines: 0; Agent: 100%; Human: 0%
  - File: `functional-codebase/src/main/java/com/bu/service/repositoryindexer/featureservice/ArtifactService.java` —
    Agent lines: 306; Human lines: 0; Agent: 100%; Human: 0%
  - File: `functional-codebase/src/main/java/com/bu/service/repositoryindexer/featureservice/ProjectService.java` —
    Agent lines: 195; Human lines: 0; Agent: 100%; Human: 0%
  - File: `functional-codebase/src/test/java/com/bu/service/repositoryindexer/featureservice/ArtifactServiceTest.java` —
    Agent lines: 133; Human lines: 0; Agent: 100%; Human: 0%
  - File: `functional-codebase/src/test/java/com/bu/service/repositoryindexer/featureservice/ProjectServiceTest.java` —
    Agent lines: 139; Human lines: 0; Agent: 100%; Human: 0%
  - File: `functional-codebase/src/main/resources/db/migration/V1__create_persistence_records.sql` — Agent lines: 4;
    Human lines: 0; Agent: 100%; Human: 0%
  - File: `functional-codebase/src/main/resources/db/migration/V2__create_project_artifact_catalog.sql` — Agent lines:
    70; Human lines: 0; Agent: 100%; Human: 0%
  - File: `functional-codebase/build.gradle` — Agent lines: 71; Human lines: 0; Agent: 100%; Human: 0%
  - File: `functional-codebase/settings.gradle` — Agent lines: 1; Human lines: 0; Agent: 100%; Human: 0%
  - File: `functional-codebase/Dockerfile` — Agent lines: 16; Human lines: 0; Agent: 100%; Human: 0%
  - File: `functional-codebase/docker-compose.yml` — Agent lines: 32; Human lines: 0; Agent: 100%; Human: 0%
  - File: `functional-codebase/trivy.yaml` — Agent lines: 2; Human lines: 0; Agent: 100%; Human: 0%
  - File: `functional-codebase/sonar-project.properties` — Agent lines: 3; Human lines: 0; Agent: 100%; Human: 0%
  - File: `functional-codebase/src/main/resources/application.properties` — Agent lines: 8; Human lines: 0; Agent: 100%;
    Human: 0%
  - File: `functional-codebase/src/main/resources/application-dev.properties` — Agent lines: 4; Human lines: 0; Agent:
    100%; Human: 0%
  - File: `functional-codebase/src/functionaltest/resources/application-test.properties` — Agent lines: 4; Human lines:
    0; Agent: 100%; Human: 0%
  - File: `functional-codebase/gradle/wrapper/gradle-wrapper.properties` — Agent lines: 5; Human lines: 0; Agent: 100%;
    Human: 0%
  - File: `functional-codebase/gradlew` — Agent lines: 94; Human lines: 0; Agent: 100%; Human: 0%
  - File: `functional-codebase/gradlew.bat` — Agent lines: 39; Human lines: 0; Agent: 100%; Human: 0%
- Verification: Docker build of the snapshot passed Gradle `dependencies`, `check`, and `bootJar`. The available
  A2-branch Semgrep job completed with zero findings; Trivy completed dependency and image scans. SonarQube was
  skipped on `a2`; the available master run predates this source and was excluded. `git diff --check` and
  `git diff --cached --check` passed; Compose configuration parsed successfully, all 27 Java files have the snapshot
  provenance header, and the report/log whitespace scan found no matches.

## AI AGENT BUILD: A2 Deliverable Evidence Reconciliation

- Uncommitted working-tree changes; no commit was created.
- `Prompt_test_log.md`, and this history entry. Also replaced the verification-status header line in 38 snapshot
  assets; no executable source logic or runtime behavior changed.
- The exact user prompt and lack of an available clarification response are recorded as Prompt 12 in
  `Prompt_test_log.md`. One agent-authored metadata hunk changed in each of:
  `functional-codebase/src/functionaltest/java/com/bu/service/ArtifactFunctionalTest.java`,
  `functional-codebase/src/functionaltest/java/com/bu/service/FunctionalTestSupport.java`,
  `functional-codebase/src/functionaltest/java/com/bu/service/ManuscriptFileFunctionalTest.java`,
  `functional-codebase/src/functionaltest/java/com/bu/service/ProjectFunctionalTest.java`,
  `functional-codebase/src/functionaltest/resources/application-test.properties`,
  `functional-codebase/src/main/java/com/bu/Application.java`,
  `functional-codebase/src/main/java/com/bu/repository/AcademicUnitRepository.java`,
  `functional-codebase/src/main/java/com/bu/repository/ArtifactRepository.java`,
  `functional-codebase/src/main/java/com/bu/repository/ProjectRepository.java`,
  `functional-codebase/src/main/java/com/bu/service/repositoryindexer/api/AcademicUnitApi.java`,
  `functional-codebase/src/main/java/com/bu/service/repositoryindexer/api/ArtifactApi.java`,
  `functional-codebase/src/main/java/com/bu/service/repositoryindexer/api/ProjectApi.java`,
  `functional-codebase/src/main/java/com/bu/service/repositoryindexer/config/AcademicUnitFixtureLoader.java`,
  `functional-codebase/src/main/java/com/bu/service/repositoryindexer/controller/AcademicUnitController.java`,
  `functional-codebase/src/main/java/com/bu/service/repositoryindexer/controller/ArtifactController.java`,
  `functional-codebase/src/main/java/com/bu/service/repositoryindexer/controller/ProjectController.java`,
  `functional-codebase/src/main/java/com/bu/service/repositoryindexer/entity/AcademicUnit.java`,
  `functional-codebase/src/main/java/com/bu/service/repositoryindexer/entity/Artifact.java`,
  `functional-codebase/src/main/java/com/bu/service/repositoryindexer/entity/ArtifactType.java`,
  `functional-codebase/src/main/java/com/bu/service/repositoryindexer/entity/ManuscriptFile.java`,
  `functional-codebase/src/main/java/com/bu/service/repositoryindexer/entity/ManuscriptFileData.java`,
  `functional-codebase/src/main/java/com/bu/service/repositoryindexer/entity/Project.java`,
  `functional-codebase/src/main/java/com/bu/service/repositoryindexer/entity/ProjectMember.java`,
  `functional-codebase/src/main/java/com/bu/service/repositoryindexer/featureservice/AcademicUnitService.java`,
  `functional-codebase/src/main/java/com/bu/service/repositoryindexer/featureservice/ArtifactService.java`,
  `functional-codebase/src/main/java/com/bu/service/repositoryindexer/featureservice/ProjectService.java`,
  `functional-codebase/src/test/java/com/bu/service/repositoryindexer/featureservice/ArtifactServiceTest.java`,
  `functional-codebase/src/test/java/com/bu/service/repositoryindexer/featureservice/ProjectServiceTest.java`,
  `functional-codebase/src/main/resources/application-dev.properties`,
  `functional-codebase/src/main/resources/application.properties`,
  `functional-codebase/src/main/resources/db/migration/V1__create_persistence_records.sql`,
  `functional-codebase/src/main/resources/db/migration/V2__create_project_artifact_catalog.sql`,
  `functional-codebase/Dockerfile`, `functional-codebase/build.gradle`,
  `functional-codebase/docker-compose.yml`, `functional-codebase/settings.gradle`,
  `functional-codebase/sonar-project.properties`, and `functional-codebase/trivy.yaml`.
  Each is a one-line replacement; retained substantive line counts and Agent/Human attribution are unchanged from the
  preceding per-file snapshots.
- Verification: inspected the snapshot's controller mappings, ZIP-entry construction, and database password fallbacks
  directly; cross-checked scanner totals and SonarQube gate status against the supplied archive. The A2 run and
  supplemental `master` run remain explicitly distinct. Compared the A2 commit's root `ProjectController`,
  `ArtifactService`, `application.properties`, and `docker-compose.yml` with the snapshot; relevant contents match
  apart from provenance headers, though the A2 run did not scan the later-added snapshot directory. The header-only
  source changes were not followed by a new build/test run; existing Docker build and test evidence for
  `functional-codebase/` is recorded in the preceding entry.