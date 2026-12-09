# Logical

Android app for learning and practicing Allen-Bradley–style PLC ladder logic: interactive scan simulation, learning pathways, Memory Shield drills, troubleshooting, and certification practice.

**Stack:** Kotlin · Jetpack Compose · Room · Navigation  
**Package / applicationId:** `com.logicalladder`

## Docs

| Doc | Contents |
| --- | --- |
| [Architecture](docs/architecture.md) | UI, ViewModels, PLC engine, Room, curriculum, data flow |
| [PLC scan model](docs/plc-scan-model.md) | Rungs, tags, three-phase scan, watchdogs, forces |
| [Database migrations](docs/database-migrations.md) | Room versions 1–4, backup rules, sandbox JSON notes |
| [SECURITY.md](SECURITY.md) | Local data, backups, JSON import, secrets |
| [LICENSE](LICENSE) | Apache License 2.0 |

## Build & run

Requirements: JDK **21**, Android SDK (compile/target SDK 36).

```bash
./gradlew assembleDebug
```

Open the project in Android Studio, sync Gradle, and run the `app` configuration on an emulator or device.

Optional release signing: set `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`, and optional `KEY_ALIAS` in the environment or gitignored `local.properties`. Without them, release assemble still succeeds (unsigned).

## Test & lint

Matches CI (`.github/workflows/android-ci.yml`):

```bash
./gradlew test
./gradlew lint
./gradlew assembleDebug
./gradlew assembleRelease
```

## Status

Under active development toward a release-ready local learning app. All progress is stored on-device.
