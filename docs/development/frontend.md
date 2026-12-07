# Angular Frontend

The standalone Angular application is located at `frontend/deployguard-ui` and targets the local backend at `http://localhost:8080/api/v1`.

## Run locally

1. Start MySQL and the Spring Boot backend with the documented database, JWT, encryption, and GitHub OAuth environment variables.
2. From `frontend/deployguard-ui`, run `npm install` when dependencies are not already installed.
3. Run `npm start` and open `http://localhost:4200`.

The backend allows only `CORS_ALLOWED_ORIGINS`, defaulting to `http://localhost:4200`. Do not configure a wildcard origin.

## Session security

The current backend returns access and rotating refresh tokens in JSON. Angular stores the session in `sessionStorage`, not persistent `localStorage`, attaches access tokens only to the configured DeployGuard API, retries a protected request after refresh, and clears the session when refresh fails. GitHub tokens never enter the frontend.

An HttpOnly same-site refresh cookie would further reduce JavaScript access to the long-lived token, but requires an intentional backend authentication-contract migration and CSRF design. That change was not silently introduced by the UI.

## Verification

- `npm run build` performs the production TypeScript and template build.
- `npm test -- --watch=false` runs Vitest, including mocked backend service contracts.
- Live GitHub OAuth requires a configured GitHub OAuth App; the UI reports configuration failures rather than simulating success.
