# Database migrations

Room database: **`logical_plc.db`**, current version **4**, `exportSchema = true`.

- Schema JSON: `app/schemas/com.logicalladder.data.local.LogicalDatabase/{1,2,3,4}.json`
- Migrations: `LogicalDatabase.ALL_MIGRATIONS` (`MIGRATION_1_2`, `MIGRATION_2_3`, `MIGRATION_3_4`)
- Builder uses `.addMigrations(*ALL_MIGRATIONS)` only — **no** destructive fallback. Missing a step fails the open instead of wiping learner data.

## Version history

| From → To | What changed |
| --- | --- |
| **1 → 2** | Added `saved_programs` (sandbox library JSON payloads) and `sandbox_draft` (single-row unsaved workspace + active library id). |
| **2 → 3** | Added `challenge_progress` (troubleshooting solve state / best attempts). |
| **3 → 4** | Added `exam_attempts` (certification attempt history). |

### Tables present at v1 (unchanged through v4)

- `node_progress` — pathway lesson unlock/completion and best score  
- `concept_mastery` — SM-2 Memory Shield fields  
- `user_stats` — XP, streak, lesson/lab counts  

Later versions only **create** new tables; existing columns were not altered.

## Backup and device transfer

`AndroidManifest` enables backup with:

- `res/xml/backup_rules.xml` (API &lt; 31 `fullBackupContent`)
- `res/xml/data_extraction_rules.xml` (API 31+ cloud backup + device transfer)

Both include:

- `logical_plc.db`
- `logical_plc.db-wal`
- `logical_plc.db-shm`

Keep those paths aligned with `LogicalDatabase.DATABASE_NAME` when renaming the DB.

## Export / import (sandbox JSON)

Separate from Room migrations: sandbox programs are JSON blobs (`payloadJson`) inside `saved_programs` / `sandbox_draft`.

- Encode version **3** (`SandboxSerializer`); decode accepts older flat `rungs` snapshots.
- `evaluateImport` rejects empty, truncated, damaged, or no-circuit payloads so a bad import does not clobber the open workspace or invent a starter circuit into the library.
- Corrupt library/draft rows are handled so a valid program can still load (see unit tests under `SandboxImportHardeningTest`, `SandboxProgramRepositoryTest`).

## Verification

Unit coverage (run with `./gradlew test`):

- `LogicalDatabaseMigrationTest` / `LogicalDatabaseUpgradeTest` — migration chain and field survival  
- `RoomSchemaExportTest` — exported schema assets present  
- `BackupRulesTest` — backup XML includes the database files  
