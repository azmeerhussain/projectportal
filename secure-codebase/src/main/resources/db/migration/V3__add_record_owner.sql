-- PA3 secure codebase: Java 17, Spring Boot 3.3.5, PostgreSQL/H2, Gradle 9.6.0.
-- Agent Contribution Weight: [100%] Agent Generated / [0%] Human Refactored.
-- Human verification: Pending

-- C3: store the creating caller's token sub on each record. Rows created before PA3 have no known owner ('').
alter table projects add column created_by varchar(255) default '' not null;
alter table projects alter column created_by drop default;

alter table artifacts add column created_by varchar(255) default '' not null;
alter table artifacts alter column created_by drop default;

create index idx_project_members_member on project_members (member_id);
