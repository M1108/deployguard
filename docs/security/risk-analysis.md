# Deterministic Risk Analysis

Ruleset version `1.0.0` evaluates only commit metadata and file evidence supplied to the engine. Findings are deduplicated by rule, finding code, and affected files. Contributions are summed and capped at 100.

## Rule weights

- Change size: 6 points at 50 lines, 12 at 200, 18 at 500, and 25 at 1,000 or more.
- Sensitive file paths: 15 points.
- Security-sensitive added-line pattern: 20 points per distinct conservative pattern category.
- Database migration or schema change: 12 points.
- API/controller contract change: 10 points.
- Production changes without changed test files: 8 points. This means only that no test files changed in the commit; it does not claim tests are absent.
- Dependency manifest or lock-file change: 10 points.

Risk bands are `LOW` 0-19, `MEDIUM` 20-39, `HIGH` 40-69, and `CRITICAL` 70-100.

## Evidence handling and limitations

Evidence is `COMPLETE`, `LIMITED`, or `UNAVAILABLE`. Missing, binary, oversized, truncated, or GitHub-omitted patches produce an explicit evidence-limitation finding with zero score. A zero score with incomplete evidence must not be interpreted as safe.

Pattern rules inspect added diff lines only and intentionally use conservative expressions. They can produce false positives and cannot prove a vulnerability exists. Suspected secret values and matching source text are never copied into findings or persisted; only the pattern category is recorded. The rules do not perform whole-repository analysis, dependency vulnerability resolution, semantic compilation, runtime testing, or proof of test coverage.
