# Database Documentation

MySQL 8 is the runtime database and Flyway owns schema evolution. Hibernate validates the schema and does not create or modify it.

- `V1__create_identity_schema.sql` creates roles, users, user-role assignments, and hashed refresh-token storage.
- `V2__create_github_integration_schema.sql` creates encrypted GitHub connections and hashed, expiring OAuth state records.
- `V3__create_analysis_schema.sql` creates user-owned analyses, findings, affected-file mappings, history indexes, score constraints, and duplicate-request keys.

Tests run the same migrations against an in-memory H2 database in MySQL compatibility mode. Runtime credentials are supplied through environment variables and are not committed.

The modular monolith preserves logical ownership for Identity, GitHub Integration, and Analysis data so those boundaries can support later service extraction.
