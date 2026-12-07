# Security Constraints

The following constraints apply throughout DeployGuard development:

- Passwords must be hashed and never logged or returned.
- JWT signing keys, refresh tokens, OAuth secrets, encryption keys, and GitHub access tokens must not be committed or logged.
- GitHub access tokens remain on the backend and are encrypted at rest.
- OAuth state must be securely generated, user-bound, short-lived, and validated on callback.
- Backend authorization is authoritative. Every repository and analysis lookup must verify ownership.
- Private GitHub data must be retained only as required for application functionality and analysis history.
- Diff content is untrusted input and must not be executed or rendered as unsafe HTML.
- Findings must redact suspected secret values from evidence, logs, and responses.
- Incomplete diff evidence must be disclosed and must not be treated as proof of safety.
- Local secrets belong in ignored environment or local configuration files.
