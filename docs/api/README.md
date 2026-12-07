# API Documentation

All application endpoints use the `/api/v1` prefix. Swagger UI is available at `/swagger-ui.html` and the OpenAPI document at `/v3/api-docs` while the backend is running.

Public endpoints:

- `POST /api/v1/auth/register`
- `POST /api/v1/auth/login`
- `POST /api/v1/auth/refresh`
- `POST /api/v1/auth/logout`
- `GET /api/v1/github/callback` (secured by the one-time OAuth state, not a bearer header)

Bearer-authenticated endpoints:

- `GET /api/v1/users/me`
- `GET /api/v1/github/connect` returns an `authorizationUrl` after authenticated OAuth-state creation
- `GET /api/v1/github/connection`
- `DELETE /api/v1/github/connection`
- `GET /api/v1/github/public/users/{username}/repositories` lists public repositories without GitHub OAuth
- `GET /api/v1/github/public/repositories/{owner}/{repository}` retrieves public repository metadata
- `GET /api/v1/github/public/repositories/{owner}/{repository}/commits` lists public commit history
- `GET /api/v1/github/public/repositories/{owner}/{repository}/commits/{sha}` retrieves a public commit and its available diff evidence
- `GET /api/v1/github/public/repositories/{owner}/{repository}/commits/{sha}/analysis` runs a non-persisted risk preview
- `GET /api/v1/github/repositories`
- `GET /api/v1/github/repositories/{repositoryId}`
- `GET /api/v1/github/repositories/{repositoryId}/commits`
- `GET /api/v1/github/repositories/{repositoryId}/commits/{sha}`
- `GET /api/v1/github/repositories/{repositoryId}/commits/{sha}/diff`
- `POST /api/v1/analyses`
- `GET /api/v1/analyses/{id}`
- `GET /api/v1/analyses`
- `GET /api/v1/repositories/{id}/analyses`
- `POST /api/v1/analyses/{id}/re-run`
- `GET /api/v1/analytics/summary`

Repository listing supports `search`, `visibility`, `language`, `sort`, `direction`, `page`, and `size`. API errors use a consistent JSON structure and never expose passwords, refresh-token hashes, OAuth state, or GitHub access tokens.

The public repository explorer remains bearer-authenticated to a DeployGuard user but does not require a GitHub connection. It can inspect only public repositories, does not prove account ownership, and is subject to GitHub's unauthenticated API rate limit. Public risk results are previews: responses explicitly set `persisted=false` and `ownershipVerified=false`, and they do not appear in personal or repository analysis history.

Commit history supports a `branch` override and defaults to the repository's default branch. Commit detail and diff responses state whether evidence is complete and list GitHub limitations. Every request first verifies repository access with the authenticated user's stored GitHub connection.

`POST /analyses` reuses the latest result for the same user, repository, commit, and current ruleset, returning `200` with `reusedExisting=true`. The explicit `/re-run` endpoint always creates a historical result with the current ruleset and returns `201`. History endpoints support pagination and optional `riskLevel` filtering.
