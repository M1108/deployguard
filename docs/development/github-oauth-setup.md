# GitHub OAuth Setup

Create a GitHub OAuth App for local development with:

- Homepage URL: `http://localhost:4200`
- Authorization callback URL: `http://localhost:8080/api/v1/github/callback`

Set these environment variables before starting the backend:

- `GITHUB_CLIENT_ID`: OAuth App client ID
- `GITHUB_CLIENT_SECRET`: OAuth App client secret
- `GITHUB_CALLBACK_URL`: callback URL registered above
- `GITHUB_FRONTEND_SUCCESS_URL`: frontend destination after success
- `GITHUB_FRONTEND_FAILURE_URL`: frontend destination after denial
- `GITHUB_TOKEN_ENCRYPTION_KEY`: Base64-encoded random 32-byte AES key
- `JWT_SECRET`: Base64-encoded random secret of at least 32 bytes
- `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`: local MySQL connection

The requested scopes default to `read:user,repo`, which is required to list public and private repositories the user can access. DeployGuard stores OAuth access tokens encrypted with AES-256-GCM and binds ciphertext to the owning DeployGuard user. OAuth state is random, hashed at rest, expiring, and single-use. A denied callback consumes the state as well.

Never place real credentials in `application.yml`. Live OAuth verification requires a real GitHub OAuth App; automated tests use isolated configuration and mocks.
