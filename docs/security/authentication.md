# Authentication Security

DeployGuard hashes passwords with BCrypt (cost 12) and never returns password hashes. Registration assigns only the `USER` role; administrative roles cannot be self-selected.

Access tokens are short-lived HS256 JWTs with issuer, subject, roles, expiry, issued-at, and `token_use=access` claims. Protected APIs are stateless and reject missing, expired, incorrectly issued, or wrong-purpose tokens.

Refresh tokens contain 256 bits of randomness. Only SHA-256 hashes are stored. Every refresh rotates the token; replaying a replaced token revokes its complete token family. Logout also revokes the family.

Secrets must be supplied through environment variables. Production values must be independently generated, at least 256 bits, and never committed or logged.
