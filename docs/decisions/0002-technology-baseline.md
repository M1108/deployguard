# ADR 0002: Technology Baseline

- Status: Accepted
- Date: 2026-11-22

## Decision

- Use Java 21 as the language and runtime baseline.
- Use Spring Boot 3.5.x with Maven and the Maven Wrapper.
- Use MySQL 8 with Flyway when persistence is introduced.
- Use Spring Security, JWT, and GitHub OAuth when identity and integration work begins.
- Use Angular and TypeScript for the frontend.
- Run the application locally without Docker, AWS, or paid services.
- Add infrastructure and dependencies only when their checkpoints require them.

Spring Boot 3.5.16 is selected for the initial backend foundation as the latest release in the specification's 3.5.x line.
