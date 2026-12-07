# Local Development Environment

The verified development baseline is:

- Java 21
- Apache Maven 3.10.1
- Git 2.53.0
- MySQL Community Server 8.0.46; the `MySQL80` Windows service was verified running
- IntelliJ IDEA 2026.1.4
- Node.js 24.22.2 or another version supported by the selected Angular release
- Angular CLI 22.3.0

The backend uses the Maven Wrapper so builds do not depend on a separately installed Maven version. `JAVA_HOME` must point to a Java 21 JDK before backend commands are run.

Docker and cloud services are not required.

## Required backend configuration

Before starting the backend, provide `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, `GITHUB_CLIENT_ID`, `GITHUB_CLIENT_SECRET`, and `GITHUB_TOKEN_ENCRYPTION_KEY` as environment variables. Never commit their values. The database account must already have access to the configured empty schema; Flyway applies migrations V1 through V3 at startup.

The current workstation can reach MySQL on `127.0.0.1:3306`, but no database credentials are available in the development terminal. Real MySQL migration and persistence verification therefore remains a local setup step. Automated integration tests use an isolated in-memory H2 database and successfully exercise all three migrations.

Run the backend from `backend/deployguard-backend` with `./mvnw spring-boot:run` after selecting Java 21. Run the frontend from `frontend/deployguard-ui` with `npm start`. The expected local URLs are `http://localhost:8080` and `http://localhost:4200`.
