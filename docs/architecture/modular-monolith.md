# Modular Monolith Architecture

DeployGuard begins as one Spring Boot application with explicit feature-module boundaries. This keeps the core workflow easy to run and test while avoiding distributed-system complexity before it provides value.

## Module Boundaries

### Identity

Owns DeployGuard users, credentials, authentication, token lifecycle, roles, authorization, and user-account operations. Other modules consume the authenticated user identity and must not access password material.

### GitHub Integration

Owns GitHub OAuth, encrypted GitHub credentials, connection lifecycle, GitHub API clients, repository access, commit retrieval, and diff retrieval. It is the only module permitted to communicate directly with GitHub or decrypt a GitHub access token.

### Analysis

Owns normalized commit-analysis input, risk rules, deterministic scoring, findings, recommendations, evidence limitations, ruleset versions, and analysis history. It consumes data supplied through an internal GitHub Integration contract and does not receive GitHub access tokens.

## Dependency Direction

Modules interact through explicit application-facing contracts. Internal persistence models and security credentials do not cross module boundaries. Shared code is limited to genuinely cross-cutting technical concerns.

## Future Extraction

Microservice extraction begins only after the complete core workflow works in the modular monolith. The intended candidates are Identity Service, GitHub Integration Service, and Analysis Service behind an API Gateway. Each extracted service will own its data. Eureka, OpenFeign, Resilience4j, and RabbitMQ will be introduced only in the later architecture phase and only for demonstrated needs.
