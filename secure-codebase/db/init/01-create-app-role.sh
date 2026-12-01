#!/bin/sh
# PA3 secure codebase: PostgreSQL 16 first-start initialisation.
# Agent Contribution Weight: [100%] Agent Generated / [0%] Human Refactored.
# Human verification: Pending
#
# T3 (CWE-250): creates the least-privilege role the application connects as. It can log in and connect, but it
# is not a superuser, cannot create databases, roles or schema objects, and gets only DML on tables (granted after
# each migration by db/flyway-callbacks/afterMigrate.sql). Values are passed as psql variables, never spliced into SQL.
set -eu
: "${APP_DB_USERNAME:?APP_DB_USERNAME is required}"
: "${APP_DB_PASSWORD:?APP_DB_PASSWORD is required}"

psql -v ON_ERROR_STOP=1 \
    --username "$POSTGRES_USER" \
    --dbname "$POSTGRES_DB" \
    -v app_user="$APP_DB_USERNAME" \
    -v app_password="$APP_DB_PASSWORD" \
    -v db_name="$POSTGRES_DB" <<'SQL'
CREATE ROLE :"app_user" LOGIN PASSWORD :'app_password'
    NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION NOBYPASSRLS NOINHERIT;
REVOKE ALL ON DATABASE :"db_name" FROM PUBLIC;
GRANT CONNECT ON DATABASE :"db_name" TO :"app_user";
REVOKE ALL ON SCHEMA public FROM PUBLIC;
GRANT USAGE ON SCHEMA public TO :"app_user";
SQL
