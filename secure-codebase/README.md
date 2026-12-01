---
 AI Contribution Weight: [ 97% ] AI Generated / [3%] Human Refactored
---

## Project Portal — secure codebase (PA3)

A centralized campus-wide ecosystem designed to showcase, share and manage academic research, course capstones and
innovative student designs.

This folder is the PA3 hardened copy of `../functional-codebase/` (PA2), which is left unchanged. The API routes and
request/response formats are the same as PA2; the changes add authentication, authorization, encryption, validation
and abuse limits. Security responses (400, 401, 403, 404, 413, 429) are expected and are not API changes.

## Current implementation status

The service implements the Domain 1 project lifecycle, academic affiliations, repository/manuscript/video metadata,
manuscript file storage, and project search described in [spec.md](../spec.md).

## Security model

- **Every endpoint needs a bearer token.** There is no public endpoint and no health check. Tokens must be RS256,
  issued by `http://localhost:9000` for audience `cs763-api`, carry a `kid` that is in the issuer's key set, and be
  within `exp`/`nbf` (30 s clock skew). `alg: none`, HS256, PS256, unknown `kid`, and tokens with `jku`/`jwk`/`x5u`/
  `x5c` headers are rejected. Missing, expired or invalid tokens get **401**.
- **Identity** is the token's `sub`; **roles** come only from the token's `roles` claim (`admin`,
  `faculty_instructor`). The owner/creator is never read from a request body; unknown body fields are rejected.
- **Rules** (deny by default):

  | Action | Who |
  |---|---|
  | Read project profiles, artifact metadata, labs/departments/courses; search | any authenticated caller |
  | Create a project | any authenticated caller (their `sub` is stored as `created_by` and added as a member) |
  | Update/delete a project; create/update/delete its artifacts; upload/delete a manuscript file | project members (including the creator) or `admin` |
  | Download a manuscript file or the manuscripts ZIP | members, `admin`, or a `faculty_instructor` linked to one of the project's courses or labs |
  | `POST /api/v1/projects/purge` | `admin` only (others get **403**) |

- **404 hides records.** When a caller is not allowed to change or download a specific project, artifact or file, the
  service answers **404 Not Found**, exactly as if the record did not exist, so callers cannot learn which records
  exist. Role-only checks that do not involve a record (purge) answer **403**.
- **Faculty links** come from `instructorAssignments` in `src/main/resources/fixtures/academic-units.json`, which maps
  token subs to course and lab ids (for example, `alice` teaches course `CS-701`, `carol` runs lab `VASL-01`).
- **Manuscript file content is encrypted** with AES-256-GCM (fresh 12-byte nonce per value, artifact id as associated
  data) before it is stored, and is decrypted only for an allowed download. The SHA-256 integrity hash is computed on
  the original bytes. Metadata and search are unchanged.
- **Abuse limits:** 120 requests per minute per token `sub` (429 with `Retry-After`), list endpoints accept optional
  `page` (default 0) and `size` (default 50, max 100) query parameters, JSON bodies are capped at 1 MiB and uploads at
  10 MB, and every write payload is validated (lengths, ranges, URL schemes, allowed media types).
- **Logs** never contain raw request input: values are sanitised and the log pattern replaces CR/LF in every message.
- **Database least privilege:** under Docker Compose, Flyway runs in a one-shot `db-migrate` container as the schema
  owner. The API connects as `projectportal_app`, which has only `SELECT/INSERT/UPDATE/DELETE` on application tables.

## Prerequisites

- Java 17 (Azul Zulu is configured as the Gradle toolchain) for local builds.
- Docker with the Docker Compose v2 plugin for the containerized service, PostgreSQL and the token issuer.

## Build and test locally

```shell
./gradlew clean build
```

On Windows, run `.\gradlew.bat clean build`. Tests need no secrets: the functional tests generate a throwaway RSA key
pair and AES key in memory for each run, and mint tokens covering every mock-issuer case (`valid`, `expired`,
`alg_none`, `hs256_key_confusion`, `unknown_kid`, `jku_injection`, ...). No token or private key is written to disk.

## Run with Docker Compose

1. Create your local secrets file (it is git-ignored) and replace every placeholder:

   ```shell
   cp .env.example .env
   openssl rand -base64 32   # paste as MANUSCRIPT_ENCRYPTION_KEY
   openssl rand -base64 24   # use for DB_OWNER_PASSWORD and, separately, DB_PASSWORD
   ```

   Compose refuses to start if `DB_OWNER_PASSWORD`, `DB_PASSWORD` or `MANUSCRIPT_ENCRYPTION_KEY` is missing, and the
   API itself refuses to start without a valid 256-bit encryption key or a token verification key.

2. Start everything (PostgreSQL, Flyway migrations, the CS763 mock token issuer v1.0.0 and the API):

   ```shell
   docker compose up --build
   ```

3. Get a token from the issuer (published on `127.0.0.1:9000` only) and call the API:

   ```shell
   TOKEN=$(curl -s -X POST -d "sub=alice&roles=user" http://localhost:9000/token | jq -r .access_token)
   curl -H "Authorization: Bearer $TOKEN" http://localhost:8080/api/v1/projects
   ```

   Use `roles=admin` or `roles=faculty_instructor` for those roles. `GET http://localhost:9000/negative` returns the
   issuer's labelled bad tokens for manual testing.

The issuer's signing keys live only in the `issuer_keys` Docker volume; never copy them into this repository. The
database role script in `db/init/` runs only when the `postgres_data` volume is first created; run
`docker compose down -v` to start from an empty database (this deletes all data).

## Run locally from the IDE

No Spring profile is active by default. Activate `dev` explicitly to use the file-backed H2 database at
`build/dev-db/projectportal`; example academic reference records are loaded for that profile. Set these environment
variables first (never commit them):

- `MANUSCRIPT_ENCRYPTION_KEY` — base64 of 32 random bytes.
- `JWT_JWK_SET_URI=http://localhost:9000/.well-known/jwks.json` with the token issuer running, or `JWT_PUBLIC_KEY` set
  to the issuer's `public.pem` contents.

To run directly against PostgreSQL, activate the `postgres` profile and set `SPRING_DATASOURCE_URL`, `DB_USERNAME` and
`DB_PASSWORD`. Flyway runs in-process unless `FLYWAY_ENABLED=false`; in that case run migrations separately as the
schema owner.

## Configuration reference

| Variable | Purpose |
|---|---|
| `JWT_JWK_SET_URI` / `JWT_PUBLIC_KEY` | Issuer JWKS URL (preferred) or RSA public key PEM. One is required. |
| `JWT_ISSUER`, `JWT_AUDIENCE` | Defaults `http://localhost:9000` and `cs763-api`. |
| `MANUSCRIPT_ENCRYPTION_KEY` | Base64 AES-256 key. Required. |
| `DB_USERNAME`, `DB_PASSWORD`, `SPRING_DATASOURCE_URL` | Runtime (least-privilege) database connection. |
| `FLYWAY_ENABLED` | `false` under Compose (migrations run in `db-migrate`). |
| `RATE_LIMIT_PER_MINUTE` | Per-caller request budget (default 120). |

## Dependency lockfile

Commit `gradle.lockfile` to Git. Regenerate it after dependency changes with `./gradlew dependencies --write-locks`
(or `.\gradlew.bat dependencies --write-locks` on Windows), then include the updated file in the same commit.
