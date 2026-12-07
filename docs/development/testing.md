# Testing and Quality Verification

## Automated checks

- Backend: `./mvnw clean verify`
- Frontend: `npm test -- --watch=false`
- Frontend production build: `npm run build`
- Frontend dependency audit: `npm audit --audit-level=moderate`

Backend integration tests use H2 and mocked GitHub HTTP responses. They verify authentication and refresh-token rotation, OAuth state handling, encrypted token lifecycle, repository ownership, commit retrieval, deterministic risk analysis, persistence, pagination, duplicate handling, re-runs, analytics, CORS, validation, and cross-user denial. These checks do not constitute live GitHub or MySQL verification.

## Live verification requirements

Real MySQL verification requires a configured database URL, username, and password. Live GitHub OAuth additionally requires an OAuth App and token-encryption key. With those values present, start both applications and manually verify registration, login, GitHub authorization, repository selection, commit inspection, analysis creation, history, and logout.

## Current limitations

- GitHub patches can be absent or truncated, so analyses record evidence completeness and never treat missing evidence as safe.
- Repository synchronization is bounded by GitHub API pagination and rate limits.
- Very large diffs can increase browser rendering time even though upstream retrieval is bounded.
- The refresh token is currently stored in `sessionStorage`; migrating it to an HttpOnly same-site cookie requires a coordinated API and CSRF design.
- A dedicated JVM dependency-vulnerability scanner is not yet configured. The frontend npm audit is part of the verification commands above.
