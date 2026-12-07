# DeployGuard

> **Status: In Development**

DeployGuard is a planned GitHub repository and commit risk analysis platform. It will help developers inspect code changes, identify changes that deserve closer review, and understand why a commit may carry operational, security, compatibility, or code-quality risk.

The project is being developed incrementally as a portfolio-grade application. The Spring Boot backend includes secure identity, GitHub integration, commit inspection, deterministic risk analysis, and history. The Angular frontend implements the complete workflow through the dashboard; live OAuth verification remains environment-dependent.

## The Problem

Commit size alone does not explain whether a change is risky. A small change to authentication, database migrations, payment logic, or a public API may need more scrutiny than a much larger documentation update. Reviewers also need to know when evidence is incomplete, such as when GitHub does not provide a patch for a binary or large file.

DeployGuard will combine GitHub commit metadata and available code differences with deterministic, explainable rules. Its results will highlight review signals, show the evidence behind each finding, and recommend areas for human review. It will not treat missing diff information as evidence that a change is safe.

## Planned User Workflow

1. **Register** using a username, email address, and password.
2. **Log in** to DeployGuard through the secured authentication flow.
3. **Connect GitHub** by authorizing DeployGuard through GitHub OAuth.
4. **Browse repositories** available to the authorized GitHub account, with search, filtering, sorting, and pagination.
5. **Select a repository** to view its details, commit history, and previous analyses.
6. **Inspect a commit** to review its metadata, changed files, additions, deletions, and available code diff.
7. **Run risk analysis** to receive an explainable score, risk level, findings, affected files, recommendations, evidence limitations, and ruleset version.
8. **Review analysis history** and reopen or re-run previous analyses.

## Planned Features

- User registration, login, logout, roles, and protected APIs
- Secure password hashing and JWT-based authentication
- GitHub OAuth connection and disconnection
- Encrypted GitHub token storage with no token exposure to the frontend
- Repository browsing, search, filtering, sorting, and pagination
- Repository ownership and access verification
- Commit history, commit details, changed-file metadata, and code-diff inspection
- Clear handling of binary files, unavailable patches, truncated patches, and large changes
- Deterministic rule-based analysis with independently testable rules
- Risk findings for change size, sensitive files, security patterns, database changes, API changes, test-file changes, and dependency changes
- Explainable scoring capped at 100 using these planned risk bands:
  - `LOW`: 0–19
  - `MEDIUM`: 20–39
  - `HIGH`: 40–69
  - `CRITICAL`: 70–100
- Persisted findings, analysis history, re-analysis, and ruleset versioning
- Angular dashboard with repository and analysis summaries
- Validation, consistent API errors, logging, API documentation, and automated tests

## Planned Technology Stack

### Backend

- Java 21
- Spring Boot 3.5.x
- Spring MVC
- Spring Data JPA and Hibernate
- MySQL 8
- Maven
- Flyway database migrations
- Spring Security
- JWT authentication
- BCrypt password hashing
- GitHub OAuth and the GitHub REST API
- Swagger and OpenAPI
- Spring Boot Actuator
- SLF4J and Logback

### Frontend

- Angular
- TypeScript
- Angular Router
- Angular HttpClient
- Reactive Forms
- RxJS

### Testing

- JUnit 5
- Mockito
- AssertJ
- Spring Boot Test
- MockMvc
- Angular testing tools

### Later Architecture Phase

- Spring Cloud Gateway
- Eureka service discovery
- OpenFeign
- Resilience4j
- RabbitMQ when a justified asynchronous workflow is introduced

## Architecture Direction

DeployGuard will begin as a modular Spring Boot monolith. Identity, GitHub integration, and risk analysis will have clear module boundaries while running as one backend application. This approach keeps local development manageable and allows the complete core user workflow to be built and verified before adding distributed-system complexity.

After the core application works end to end, a later phase will evaluate extracting the modules into an Identity Service, GitHub Integration Service, and Analysis Service behind an API Gateway. Service discovery, separate service-owned databases, inter-service resilience, and asynchronous messaging will be introduced only where the application has a concrete need for them.

## High-Level Roadmap

1. **Planning and environment** — establish the repository, documentation, local tools, and architecture decisions.
2. **Backend foundation** — create the Spring Boot application, database integration, migrations, validation, error handling, logging, health checks, and API documentation.
3. **Identity and security** — implement registration, authentication, JWT lifecycle, roles, authorization, and ownership enforcement.
4. **GitHub integration** — implement secure OAuth, repository access, commit retrieval, and diff handling.
5. **Risk analysis** — build deterministic rules, score aggregation, explanations, recommendations, persistence, and history.
6. **Angular application** — create the user interface for authentication, GitHub connection, repositories, commits, analyses, and dashboard data.
7. **Quality review** — verify the complete user flow, automated tests, failure handling, security, performance, and local documentation.
8. **Microservices evolution** — extract services and add distributed infrastructure after the core application is complete.

## Local Development Goal

DeployGuard is intended to run entirely on a developer's local machine using Java, Maven, MySQL, Node.js, and Angular tooling. Docker, AWS, cloud hosting, and paid services are not required for the planned application.

Local setup and run instructions will be added as the corresponding development checkpoints are completed.

## Current Implementation Status

| Area | Status |
| --- | --- |
| Git repository setup | Complete |
| Project README | Complete |
| Backend foundation | Complete |
| Authentication and authorization | Implemented (backend) |
| GitHub OAuth and repository browsing | Implemented (live credential verification pending) |
| GitHub commit inspection | Implemented (backend; mocked GitHub verification) |
| Risk analysis engine | Implemented (ruleset 1.0.0) |
| Analysis persistence and history | Implemented (backend) |
| Angular frontend | Implemented through dashboard (live OAuth verification pending) |
| Microservices extraction | Planned for a later phase |

## Project Principles

- Build and verify one checkpoint at a time.
- Keep risk results deterministic, explainable, and versioned.
- State evidence limitations clearly.
- Protect passwords, JWTs, OAuth credentials, and GitHub tokens.
- Enforce repository and analysis ownership in the backend.
- Keep GitHub as the source of truth for repository and commit data.
- Prefer a working, well-tested core application before introducing distributed infrastructure.

