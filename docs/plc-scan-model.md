# PLC scan model

Logical’s simulator (`PlcScanEngine`) follows a Rockwell-style three-phase scan. Each call to `stepScan(deltaMs)` advances one cycle and returns a `PlcSnapshot` for the UI.

## Program shape

- A `LadderProgram` has a **MainRoutine** (`id = "main"`) plus optional **subroutines** (`PlcRoutine`).
- Each routine is an ordered list of `LadderRung`s: left-rail **inputs** (`LadderNode` / `InputInstruction`) and right-rail **outputs** (`OutputInstruction`).
- Parallel OR logic uses `ParallelBranchNode` (branches of node lists).
- Tags live in typed maps: bool, int, analog (0–100%), timers, counters, shift registers, sequencers, FIFOs, PID loops.
- Optional `ProcessPlantModel` (`NONE`, `TANK_FILL`, `CNC_AXIS`) couples outputs to simple plant physics after the output phase.

I/O pins are addressed as `I:0/n` and `O:0/n` for the hardware rack and force UI. Forces override the image table for the forced tag.

## Scan cycle

1. **Input scan** (`latchInputPinsToImageTable`)  
   Copy physical input pin states into the bool image table, then overlay any active **input** forces.

2. **Logic scan** (`executeRoutine` on MainRoutine)  
   Walk rungs left-to-right. Continuity through input instructions energizes outputs.  
   Supports XIC/XIO, compare/limit (GRT/LES/EQU/LIM), one-shots (OSR/OSF/ONS), OTE/OTL/OTU, TON/TOF/RTO, CTU/CTD/RES, MOV/Math, BSL, SQO, FFL/FFU, PID, JSR/SBR, JMP/LBL.  
   JSR nests into named/id subroutines; JMP/LBL can retarget the rung cursor within a routine.

3. **Output scan**  
   Apply **output** forces, build the I/O pin snapshot, and (when `deltaMs > 0` and no watchdog fault) step plant physics.

Diagnostics on the snapshot include per-phase nanosecond timings, peak total scan time, rung metrics, energized node/rung sets, and executed routine ids.

## Watchdogs

Logic evaluation stops and sets `PlcWatchdogFault` when:

| Limit | Constant | Typical trip |
| --- | --- | --- |
| JSR nesting / recursion | `MAX_JSR_DEPTH = 8` | Nested/recursive subroutine call |
| JMP loops in one scan | `MAX_JUMPS_PER_SCAN = 64` | Backward jump thrash |

While a watchdog fault is latched, further logic and plant steps are skipped until cleared.

## Forces and I/O

- `setInputTag` / `setAnalogTag` / `setIntTag` update live process values from the sandbox controls.
- `setForce(tag, value?)` writes or clears a force; forced values win over physical inputs for that tag.
- Member access (e.g. `T1.DN`, `C1.ACC`, `SQ.POS`) is resolved by `readBoolTag` / `readNumericTag`.

## Sandbox persistence

Sandbox circuits serialize as versioned JSON (`SandboxSerializer`, current encode version **3**). Import goes through `evaluateImport`, which rejects empty, truncated, damaged, or instruction-less payloads so a bad paste cannot replace the open workspace with a synthesized starter rung.
