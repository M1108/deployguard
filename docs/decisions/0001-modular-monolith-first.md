# ADR 0001: Start with a Modular Monolith

- Status: Accepted
- Date: 2026-11-22

## Context

DeployGuard needs clear Identity, GitHub Integration, and Analysis responsibilities. Building distributed services before the complete workflow exists would add deployment, networking, consistency, and failure-handling work without validating the core product.

## Decision

Build one Spring Boot application with explicit feature-module boundaries. Complete and verify registration, GitHub connection, repository and commit inspection, risk analysis, history, and the frontend before extracting services.

## Consequences

Local development and end-to-end testing remain straightforward. Module APIs and data ownership must still be respected so extraction remains practical. Microservice infrastructure is deferred to the dedicated evolution phase.
