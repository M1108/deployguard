# Product Scope

DeployGuard will allow an authenticated user to connect a GitHub account, browse authorized repositories, inspect commits and available diffs, and run deterministic risk analysis against a commit.

The MVP includes secure identity management, GitHub OAuth, repository and commit inspection, explainable findings, persisted analysis history, and an Angular frontend. Risk scores use these bands:

- LOW: 0–19
- MEDIUM: 20–39
- HIGH: 40–69
- CRITICAL: 70–100

Incomplete GitHub diff evidence must be disclosed in analysis results and must never be interpreted automatically as safe.

The application is developed locally without Docker, AWS, cloud hosting, or paid services.
