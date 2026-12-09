# Architecture

Logical is a single-module Android app (`com.logicalladder`) built with Kotlin, Jetpack Compose, Navigation, and Room. Package layout mirrors the runtime layers.

## Modules

| Area | Package / location | Role |
| --- | --- | --- |
| UI | `ui/screens`, `ui/components`, `ui/theme` | Compose screens, ladder canvas, I/O deck, diagnostics |
| Navigation | `ui/LogicalApp.kt` | Bottom bar / rail: Missions, Drills, Sandbox, Catalog; nested lesson, bench, troubleshooting, certification routes |
| ViewModels | `ui/viewmodel` | Screen state, scan loop orchestration, progress and exam sessions |
| PLC engine | `plc` | Ladder models, scan engine, validator, sandbox JSON, patterns / cross-ref helpers |
| Persistence | `data/local`, `data/repository` | Room DB `logical_plc.db`, progress + sandbox repositories, SM-2 scheduler |
| Curriculum | `data/curriculum` | Pathways, lessons, knowledge templates, troubleshooting challenges, certification catalogs (in-memory) |
| Entry | `MainActivity` | Builds Room + repositories, ViewModel factory, hosts `LogicalApp` |

## Data flow

```
MainActivity
  └─ LogicalDatabase → LogicalDao
        ├─ ProgressRepository  → MainViewModel, LessonViewModel, TroubleshootingViewModel, CertificationViewModel
        └─ RoomSandboxProgramRepository → SandboxViewModel
Curriculum catalogs (static Kotlin) → ViewModels / screens (read-only content)
SandboxViewModel → PlcScanEngine.stepScan → PlcSnapshot → Compose UI
```

- **Missions / Pathway** — unlock and complete curriculum nodes; XP and streak live in `user_stats` / `node_progress`.
- **Drills (Memory Shield)** — SM-2 spaced repetition over concept mastery (`concept_mastery`); due queue and drill sessions run in `MainViewModel`.
- **Sandbox** — editable ladder + live scan; drafts and library rows in Room; export/import JSON via `SandboxSerializer`.
- **Catalog (Knowledge Bank)** — browse concepts and templates from curriculum catalogs; can deep-link into lessons or bench templates.
- **Troubleshooting / Certification** — challenge and exam catalogs plus Room progress (`challenge_progress`, `exam_attempts`); both drive the same scan engine for hands-on verification where needed.
- **Test bench** — curriculum bench templates loaded into the sandbox-style simulator for guided labs.

ViewModels expose `StateFlow` UI state; Compose collects with lifecycle awareness. There is no network backend: all learner state is local Room data (with Android Auto Backup of the database files).

## Key runtime types

- `LadderProgram` / `LadderRung` / instruction nodes — program representation.
- `PlcScanEngine` / `PlcSnapshot` — scan execution and UI feedback.
- `SandboxWorkspaceSnapshot` — editable sandbox state (tags, rungs, forces, plant model).
- Room entities — pathway progress, mastery, stats, saved programs, draft, challenges, exams.

See also: [PLC scan model](plc-scan-model.md), [Database migrations](database-migrations.md).
