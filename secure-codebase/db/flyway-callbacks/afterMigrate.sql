-- PA3 secure codebase: PostgreSQL 16 Flyway callback (run by the db-migrate container as the schema owner).
-- Agent Contribution Weight: [100%] Agent Generated / [0%] Human Refactored.
-- Human verification: Pending

-- T3 (CWE-250): the application role gets row-level DML on application tables only. It cannot alter or drop
-- tables, create objects, or touch Flyway's migration history.
GRANT USAGE ON SCHEMA public TO "${appuser}";
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO "${appuser}";
REVOKE ALL ON TABLE flyway_schema_history FROM "${appuser}";
