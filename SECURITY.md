# Security

Logical is an offline-first Android learning app. There is no cloud API or account system in-app.

## Local data

- Learner progress, Memory Shield mastery, sandbox programs/drafts, challenge progress, and exam attempts live in Room (`logical_plc.db`).
- Android Auto Backup / device transfer is enabled for that database (and WAL companions). Treat a restored backup as full access to the previous device’s learner state.
- The app does not encrypt the database at rest beyond what the platform provides for app-private storage.

## Sandbox JSON import

Users can paste or load sandbox program JSON. Imports are untrusted input:

- Parsing is pure Kotlin and returns controlled failure results (no crash on malformed JSON).
- Empty, truncated, damaged, or instruction-less payloads are rejected and do not replace the open workspace.
- Imported content is ladder/tag data only; do not extend the format to execute scripts or load remote resources without a dedicated threat model.

## Secrets and signing

- Do not commit keystores, `local.properties`, `.env`, or API keys. `.gitignore` already excludes `*.jks`, `*.keystore`, `debug.keystore`, `local.properties`, and `.env`.
- Release signing is optional: Gradle reads keystore path/passwords from the environment or gitignored `local.properties`. A checkout without secrets still builds (release may be unsigned).
- No production secrets belong in the repository or in documentation examples.

## Reporting

If you find a security issue in this project, open a private report with the repository maintainers (GitHub Security Advisories if enabled, otherwise a direct maintainer contact). Please avoid filing public issues for exploitable flaws until a fix is available.
