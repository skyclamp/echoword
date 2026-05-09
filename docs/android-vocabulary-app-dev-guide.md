# EchoWord Android Vocabulary App Development Guide

## Status

Accepted development baseline after Opus review. This document converts the accepted product plan in `docs/android-vocabulary-app-plan.md` into an execution guide for implementation.

## Source of truth

- Product plan: `docs/android-vocabulary-app-plan.md`
- Algorithm reference: `/Users/wenkai/workspace/anki/docs/anki-memory-algorithm-porting.md`
- Current project: single-module Android app under `:app`

## Development rules

| Area | Rule |
| --- | --- |
| Primary goal | Build the accepted MVP: local Android vocabulary review app with Anki-like FSRS scheduling. |
| Implementation order | Risk-first: prove FSRS and scheduling correctness before investing heavily in UI polish. |
| Milestone granularity | Fine-grained tasks with acceptance criteria and targeted validation commands. |
| Dependency management | Use `gradle/libs.versions.toml` as the central dependency catalog. |
| Tooling | Gradle/Android Studio for Android work. If Python helper scripts are ever needed, prefer `uv`. |
| Validation | Run targeted relevant tests by default. Do not run the full test suite unless explicitly requested or a milestone requires confirmation. |
| Subagents | Use `claude-opus-4.7` before implementation, after FSRS, and after import/queue integration. |
| Git commits | Work on the current branch. Automatically commit user-visible feature slices, not every tiny task. |
| FSRS golden values | Generate reference values with a small Rust helper that calls the `fsrs` crate. |
| UI workflow | After FSRS/state-machine risk is reduced, UI may proceed in parallel with mocked/demo state while data integration continues. |
| ZIP import scope | Only root `words.csv` and files directly under `audio/` are accepted. |
| Compose previews | Add lightweight Preview/demo states for key screens only. |
| Room schema exports | Defer schema export commits until release migration work starts. |
| Module strategy | Add a pure JVM/Kotlin `:core:scheduler` Gradle module for scheduler and FSRS code. Keep Android app code in `:app`. |
| Test conventions | Test packages mirror source packages; test class names end with `Test`. |
| Scheduler API | `:core:scheduler` exposes pure Kotlin domain services such as `FsrsScheduler` and `QueuePlanner`; it must not depend on Android or Room. |
| Answer application | `:core:scheduler` includes pure answer-application services that return card updates and revlog drafts; `:app` persists them. |
| Golden artifacts | Commit both `tools/fsrs-golden/` and small deterministic golden fixtures. |
| Import/audio dependencies | Platform APIs only for ZIP, CSV, and audio unless this decision is explicitly revisited. |
| Preview state | Share production UI state data classes; keep Preview/demo factories separate. |
| Documentation commits | Commit documentation updates with their related feature slice, not as unrelated automatic commits. |
| Migration gate | Before any build intended for real long-term user/device use, replace destructive migration with explicit Room migrations and exported schemas. |
| Import staging | Model import staging explicitly with testable `ImportPlan`, `ImportRow`, `ImportIssue`, and `ImportSummary` types. |
| MVP test levels | JVM/unit tests plus manual smoke checks. No instrumentation or Compose UI tests required for MVP unless this is revisited. |
| Accessibility | Include basic accessibility acceptance for key UI: clear text/content descriptions and reasonable touch targets. |
| Toolchain alignment | Before feature work, align AGP, Kotlin, Compose compiler plugin, KSP, Java target, and JVM target in the version catalog/build files. |

## Architectural direction

- Kotlin + Jetpack Compose + MVVM.
- `:core:scheduler` contains Android-independent scheduler code, FSRS, time abstractions, and JVM tests.
- It exposes pure domain services, including queue planning and answer application, but not Android repositories or Room-backed use cases.
- `:app` contains Android UI, Room, DataStore, import/storage integration, and app wiring.
- Room for durable local words/cards/revlog data.
- DataStore Preferences for scheduling settings.
- Navigation Compose for app navigation.
- KSP for Room code generation.
- Manual app container or lightweight dependency wiring; avoid Hilt unless dependency wiring becomes a real blocker.

## Milestone 0: Baseline project audit

Purpose: understand the generated Android project and establish a safe baseline before adding app architecture.

Tasks:

1. Inspect Gradle, manifest, package namespace, and generated test structure.
2. Confirm current AGP/Kotlin compatibility and whether Compose support is already enabled.
3. Record the exact targeted validation commands available in the project.
4. Identify any generated files that should remain untouched unless required.

Acceptance criteria:

- The project structure and current build configuration are understood.
- The next dependency changes are known and limited.
- No product code is changed in this milestone.

Targeted validation:

```bash
./gradlew :app:tasks --quiet
```

Suggested commit point:

- No commit if no files changed.

## Milestone 1: Build foundation, scheduler module, and app shell

Purpose: prepare the Android app for Compose, Room, DataStore, navigation, and a pure JVM scheduler module.

Tasks:

1. Add and centralize dependencies/plugins in `gradle/libs.versions.toml`:
   - Kotlin JVM plugin for `:core:scheduler`;
   - Kotlin Android plugin if missing;
   - Kotlin Compose compiler plugin for Kotlin 2.x (`org.jetbrains.kotlin.plugin.compose`);
   - a Kotlin version compatible with AGP, KSP, and Compose;
   - Compose BOM and core Compose UI/material dependencies;
   - Activity Compose;
   - Lifecycle ViewModel Compose;
   - Navigation Compose;
   - Room runtime, KTX, compiler via KSP;
   - DataStore Preferences;
   - coroutine/test dependencies as needed.
2. Update `app/build.gradle.kts`:
   - enable Kotlin Android;
   - enable Compose and the Kotlin Compose compiler plugin;
   - configure KSP;
   - raise Java/Kotlin target to 17 if required by the selected Android/Compose toolchain;
   - preserve `minSdk = 34`;
   - keep dependencies version-catalog based.
3. Add a `:core:scheduler` module:
   - JVM/Kotlin only;
   - no Android dependencies;
   - use the same Kotlin version and compatible JVM target as the app;
   - owns FSRS, scheduling states, interval types, scheduler time helpers, and pure domain services.
4. Register `:core:scheduler` in `settings.gradle.kts`.
5. Add `MainActivity` as the Compose entry point.
6. Add initial theme package and basic navigation routes:
   - Home;
   - Study;
   - Import;
   - Word list;
   - Settings.
7. Add a small app container for repositories/use cases once the data layer exists.

Acceptance criteria:

- Debug APK assembles with a Compose Home shell.
- `:core:scheduler` compiles independently.
- Navigation route definitions compile.
- No scheduler, import, or database behavior is faked beyond minimal placeholders.

Targeted validation:

```bash
./gradlew :core:scheduler:compileKotlin :app:assembleDebug
```

Suggested commit point:

- Commit after the Compose shell compiles.

## Milestone 2: Pure scheduler domain model and scheduler clock

Purpose: create Android-independent core models and deterministic time handling before implementing FSRS.

Tasks:

1. In `:core:scheduler`, add domain enums and models:
   - `CardKind`;
   - `CardType`;
   - `CardQueue`;
   - `Rating`;
   - `ReviewKind`;
   - `MemoryState`;
   - scheduler interval types.
2. Add a scheduler clock abstraction:
   - current Unix seconds;
   - scheduler day index;
   - next rollover timestamp;
   - collection timezone plus 4 AM rollover.
3. Implement due semantics:
   - `Learn` due uses Unix seconds;
   - `Review` and `DayLearn` due use scheduler day index.
4. Add focused unit tests for rollover behavior and due interpretation.

Acceptance criteria:

- Time calculations are deterministic in unit tests.
- The dual meaning of `due` is explicit in code and tests.
- Timezone policy matches the product plan: store collection creation timezone and use it with 4 AM rollover.

Targeted validation:

```bash
./gradlew :core:scheduler:test
```

Suggested commit point:

- Commit after scheduler clock and due semantics tests pass.

## Milestone 3: Pure Kotlin FSRS port

Purpose: de-risk the hardest correctness dependency before database/UI integration.

Tasks:

1. In `:core:scheduler`, port FSRS-6 formulas from the algorithm reference:
   - default 21 parameters;
   - stability/difficulty bounds;
   - retrievability;
   - next interval from stability and desired retention;
   - initial stability/difficulty for first rating;
   - success stability update;
   - failure stability update;
   - short-term stability branch;
   - difficulty update;
   - `nextStates()` for Again/Hard/Good/Easy.
2. Add a small Rust helper under `tools/fsrs-golden/` to generate golden values from the `fsrs` crate.
   - Keep generated golden fixtures deterministic and small.
   - Commit both the helper source and the fixtures used by tests.
   - Do not depend on the helper at app runtime.
   - If Python scripts are ever introduced around fixtures, manage them with `uv`.
3. Add golden-value unit tests:
   - first-review initialization for all four ratings;
   - review after nonzero elapsed days;
   - same-day short-term branch;
   - interval calculation at desired retention 0.9;
   - clamp behavior.
4. Keep this module free of Android dependencies.

Acceptance criteria:

- Kotlin FSRS output matches golden values within a documented floating-point tolerance.
- First-review no-history path is explicitly tested.
- FSRS code can be reused by JVM unit tests without Android runtime.

Targeted validation:

```bash
./gradlew :core:scheduler:test --tests '*Fsrs*'
```

Suggested commit point:

- Commit after FSRS golden tests pass.

## Milestone 4: Anki-like scheduling state machine

Purpose: implement New/Learn/Review/Relearn behavior and button interval decisions.

Tasks:

1. Implement current card state resolution from card fields.
2. Implement New card transitions:
   - learning steps `[1, 10]` minutes;
   - graduation via Good/Easy;
   - memory state initialized from FSRS rating.
3. Implement Learn transitions:
   - step countdown;
   - intraday vs day-level due conversion;
   - graduation to Review.
4. Implement Review transitions:
   - FSRS next state application;
   - Again enters Relearn;
   - Hard/Good/Easy stay Review;
   - review interval fuzz.
5. Implement Relearn transitions:
   - relearn step `[10]` minutes;
   - review interval preservation/update rules.
6. Implement button interval labels for UI.
7. Implement pure answer application that returns:
   - card field updates;
   - revlog draft values;
   - next queue/update hints.
8. Add unit tests for representative transitions, interval labels, answer application, and revlog draft values.

Acceptance criteria:

- All four card states produce Again/Hard/Good/Easy next states.
- Answer application is deterministic and side-effect free in `:core:scheduler`.
- `reviewsPerDay` semantics remain outside the per-card state machine.
- Review fuzz uses stable card ID plus reps and never mutates card IDs.

Targeted validation:

```bash
./gradlew :core:scheduler:test --tests '*Scheduling*' --tests '*State*'
```

Suggested commit point:

- Commit after state-machine tests pass.

## Milestone 4.5: Parallel UI demo path

Purpose: once FSRS/state-machine risk is reduced, let Compose UI move forward with mocked/demo state while Room/import integration continues.

Tasks:

1. Define UI state models that mirror real domain outputs:
   - home counts;
   - study card render state;
   - answer button labels;
   - import summary;
   - word list rows;
   - settings values.
2. Add lightweight demo repositories or preview state factories.
3. Build key screen previews for:
   - Home;
   - Study question side;
   - Study answer side;
   - Import summary;
   - Settings.
4. Keep demo state isolated so it can be removed or swapped when real repositories are connected.

Acceptance criteria:

- UI can be developed without blocking on Room/import completion.
- Preview/demo factories use the same UI state data classes as production ViewModels.
- Preview/demo code does not bypass real scheduler behavior once the real flow is wired.

Targeted validation:

```bash
./gradlew :app:compileDebugKotlin
```

Suggested commit point:

- Commit after key screen previews/demo states compile.

Subagent review:

- Ask a `claude-opus-4.7` subagent to review FSRS and scheduling correctness after Milestone 3 or Milestone 4, before relying on the scheduler from the app.

## Milestone 5: Room schema and repositories

Purpose: persist words, cards, revlogs, and app-visible data without UI coupling.

Tasks:

1. Add Room entities:
   - `WordEntity`;
   - `CardEntity`;
   - `RevlogEntity`.
2. Include important scheduling fields:
   - `ctype`;
   - `queue`;
   - `due`;
   - `intervalDays`;
   - `easeFactor`;
   - `reps`;
   - `lapses`;
   - `remainingSteps`;
   - `stability`;
   - `difficulty`;
   - `desiredRetention`;
   - `decay`;
   - `lastReviewTime`;
   - `isActive`;
   - `clozeOrdinal`.
3. Add DAOs for:
   - queue queries;
   - word list;
   - card lookup/update;
   - revlog insert/counts;
   - import transactions.
4. Add repositories that expose domain-friendly APIs.
5. Configure Room destructive migration for development only, with a release reminder to add explicit migrations.
6. Map Room entities to/from `:core:scheduler` domain models without leaking Android or Room types into the scheduler module.
7. Keep `easeFactor` only for Anki-style compatibility/revlog semantics; do not use it as the primary FSRS scheduling input.

Acceptance criteria:

- Room compiles through KSP.
- Queue-related queries can fetch intraday learning, day learning, review, and new cards separately.
- Repositories hide entity details from UI.

Targeted validation:

```bash
./gradlew :core:scheduler:test :app:kspDebugKotlin :app:compileDebugKotlin
```

Suggested commit point:

- Commit after Room schema and repositories compile.

## Milestone 6: DataStore settings

Purpose: provide a single source of truth for scheduler settings.

Tasks:

1. Add DataStore-backed settings repository.
2. Store defaults:
   - `collectionCreatedAt`;
   - `collectionTimezone`;
   - `rolloverHour = 4`;
   - `newPerDay = 20`;
   - `reviewsPerDay = 200`;
   - `desiredRetention = 0.9`;
   - `sameWordBuryEnabled = true`;
   - `learnAheadSeconds = 1200`;
   - fixed learning/relearning steps.
3. Ensure settings changes apply to the next study session, not the active queue.
4. Add focused tests for default mapping if practical.

Acceptance criteria:

- DataStore is the only config source.
- Defaults match the accepted product plan.
- Settings repository returns a complete scheduler config object.

Targeted validation:

```bash
./gradlew :app:compileDebugKotlin
```

Suggested commit point:

- Commit after settings repository is wired and compiles.

## Milestone 7: Import pipeline and sample data

Purpose: load words and generate cards safely.

Tasks:

1. Implement ZIP import:
   - require `words.csv`;
   - allow optional files directly under `audio/`;
   - reject nested directories and any top-level files other than `words.csv` and `audio/` audio entries;
   - reject path traversal and unsafe normalized paths.
2. Implement CSV parsing for:
   - `word`;
   - `phonetic`;
   - `meaning_cn`;
   - `meaning_en`;
   - `example`;
   - `cloze`;
    - `audio_uri`;
    - `tags`.
    - `tags` uses `|` as the in-field delimiter.
   - Use platform/JDK parsing only unless this decision is explicitly revisited.
   - Cover CSV edge cases in tests: UTF-8 BOM, CRLF, quoted commas, escaped quotes, embedded newlines, empty trailing fields, and blank optional columns.
3. Implement import staging:
   - parse;
   - validate;
   - resolve audio entries;
   - detect duplicates;
   - generate summary;
   - commit in one Room transaction.
   - Represent staging with explicit `ImportPlan`, `ImportRow`, `ImportIssue`, and `ImportSummary` models.
4. Implement duplicate modes chosen per import:
   - skip;
   - update existing word while preserving card progress;
   - create duplicate word.
5. On update:
   - keep existing renderable card progress;
   - add newly available card kinds;
   - mark newly unrenderable cards inactive;
   - never recreate existing cards.
6. Implement Anki-style cloze parsing:
   - one card per ordinal;
   - no hint support in MVP.
7. Copy imported audio into app-private storage.
   - Use platform audio APIs for playback.
8. Load bundled sample words from `app/src/main/assets/sample/words.csv` and bundled sample audio from `app/src/main/assets/sample/audio/`, then copy bundled audio into app-private storage.

Acceptance criteria:

- Import reports only summary counts to UI.
- Unsafe ZIP paths are rejected.
- ZIP packages with nested audio directories or unexpected top-level files are rejected.
- Card IDs remain stable after update imports.
- Card generation follows data availability rules.
- Import staging models are directly unit-testable.
- Bundled sample asset paths are fixed and documented.

Targeted validation:

```bash
./gradlew :app:testDebugUnitTest --tests '*Import*' --tests '*Cloze*'
```

Suggested commit point:

- Commit after ZIP import, cloze parsing, and sample loading tests pass.

## Milestone 8: Queue builder and answer persistence

Purpose: connect stored cards, scheduler config, and revlog writes into a working study session core.

Tasks:

1. Build study queues in priority order:
   - due intraday learning;
   - due interday learning;
   - due review cards up to `reviewsPerDay`;
   - new cards up to `newPerDay`.
2. Apply same-word bury at queue/session level using `SchedulerConfig.sameWordBuryEnabled`.
3. Produce a study item with:
   - word;
   - card;
   - card kind render data;
   - scheduling button states;
   - interval labels.
4. Persist answers:
   - update card fields;
   - increment reps/lapses as appropriate;
   - write revlog;
   - update `lastReviewTime`;
   - update in-memory queue without rebuilding active session from settings changes.
5. Add focused tests for queue ordering, caps, burying, and revlog fields.

Acceptance criteria:

- A repository/use case can start a session and answer cards without UI.
- `reviewsPerDay` limits Review cards only.
- Intraday learning remains available even if review limit is reached.
- Revlog interval encoding follows positive days and negative seconds.

Targeted validation:

```bash
./gradlew :app:testDebugUnitTest --tests '*Queue*' --tests '*Answer*' --tests '*Revlog*'
```

Suggested commit point:

- Commit after a non-UI study session can be started and answered in tests.

Subagent review:

- Ask a `claude-opus-4.7` subagent to review import, queue, answer persistence, and data-loss risks after this milestone.

## Milestone 9: Compose UI integration

Purpose: expose the working core through the MVP screens.

Tasks:

1. Home screen:
   - today counts;
   - learned words;
   - total reviews;
   - streak;
   - Start action;
   - Import/Word list/Settings navigation.
2. Study screen:
   - question first;
   - manual answer reveal;
   - render all selected card kinds;
   - audio autoplay for `audio_to_word`;
   - replay button;
   - Again/Hard/Good/Easy buttons with interval labels;
   - session complete state.
3. Import screen:
   - ZIP picker;
   - duplicate mode prompt per import;
   - summary result.
4. Word list screen:
   - read-only imported words;
   - enough fields to confirm import.
5. Settings screen:
   - daily new card limit;
   - daily review limit;
   - desired retention;
   - same-word bury toggle;
   - note that changes apply next session.
6. Replace demo repositories/state factories with real repositories and use cases.

Acceptance criteria:

- UI can complete the core flow: sample/imported word -> study -> answer -> next card.
- All text is simplified Chinese.
- UI does not bypass scheduler repositories.
- Key screens retain lightweight Preview/demo states for visual development.
- Key buttons/actions have visible text or content descriptions, and primary touch targets are not unreasonably small.

Targeted validation:

```bash
./gradlew :app:compileDebugKotlin
```

Suggested commit point:

- Commit after the end-to-end UI flow compiles and can be manually smoke-tested.

## Milestone 10: Focused hardening before MVP handoff

Purpose: remove high-risk edge-case gaps without expanding scope.

Tasks:

1. Review FSRS and scheduling tests against the algorithm reference.
2. Add missing tests for:
   - first review;
   - same-day reviews;
   - path traversal ZIP cases;
   - duplicate update preserving card IDs;
   - cloze multiple ordinals.
3. Confirm destructive Room migration is still development-only and document release migration work.
4. Keep Room schema export commits deferred until explicit release migration work begins.
5. Before any build intended for real long-term user/device use, replace destructive migration with explicit Room migrations and exported schemas.
6. Add a manual smoke-test checklist to this guide or a follow-up QA guide.
7. Ask a `claude-opus-4.7` subagent to review scheduler/import risks.
8. Run only targeted validation unless the user explicitly asks for a full test/build pass.

Acceptance criteria:

- Known MVP deferrals remain documented and not accidentally half-implemented.
- High-risk scheduler/import behaviors are covered by focused tests.
- MVP relies on JVM/unit tests plus the manual smoke checklist; instrumentation and Compose UI tests are optional post-MVP additions.
- No automatic scope expansion into SM-2 fallback, Anki import, load balancer, undo, leech handling, or detailed stats.

Targeted validation:

```bash
./gradlew :core:scheduler:test --tests '*Fsrs*' --tests '*Scheduling*' && ./gradlew :app:testDebugUnitTest --tests '*Import*' --tests '*Queue*'
```

Suggested commit point:

- Commit after hardening tests pass.

## Out of scope for MVP

- FSRS parameter training.
- SM-2 fallback.
- Legacy Anki collection import.
- Load balancer.
- Undo.
- Leech tagging.
- Detailed stats, charts, calendars, and FSRS retrievability graphs.
- Full wordbook/deck management.
- Hilt unless dependency wiring becomes painful.
- Third-party CSV/media helper libraries unless the platform-only decision is explicitly revisited.
- Instrumentation tests and Compose UI tests unless explicitly revisited.

## Commit policy details

- Work directly on the current branch.
- Automatically commit only coherent, user-visible feature slices.
- Do not create separate automatic commits for unrelated documentation-only edits.
- Include documentation updates in the same commit as the related implementation slice.
- Include generated Room schema files only after release migration work begins.

## Manual smoke-test checklist

Run this manually after the end-to-end UI flow is wired:

1. Fresh install opens the Chinese Home screen and loads bundled sample words.
2. Home shows today counts, learned words, total reviews, and streak.
3. Starting study shows a question side first.
4. `audio_to_word` cards autoplay and the replay button works.
5. Tapping "显示答案" reveals the answer and four rating buttons.
6. Rating a card writes progress and advances to the next card or completion state.
7. Import accepts a valid ZIP with root `words.csv` and direct `audio/` files.
8. Import rejects unsafe or unexpected ZIP paths and reports summary counts.
9. Duplicate import asks for a per-import action.
10. Word list shows imported words read-only.
11. Settings changes are saved and apply to the next study session.
12. Key controls are understandable in Chinese, have accessible text/content descriptions where needed, and have reasonable touch targets.

## Subagent review checkpoints

1. Before implementation starts: review this development guide and the accepted product plan for missing execution risks.
2. After FSRS/scheduler milestones: review formula fidelity, first-review initialization, state transitions, and fuzz assumptions.
3. After import/queue/answer integration: review ZIP safety, duplicate update behavior, card ID stability, queue caps, burying, and revlog persistence.

## Opus review response

The pre-acceptance Opus review recommended accepting the guide with small edits. The guide now resolves the blocking items it found:

- product plan and development guide no longer conflict on auto-commit policy;
- Milestone 1 explicitly covers Kotlin/Compose/KSP/JDK toolchain alignment;
- `:core:scheduler` registration in `settings.gradle.kts` is explicit;
- Milestone 1 validation uses debug APK assembly instead of compile-only validation;
- CSV platform parsing risks are covered by required edge-case tests;
- bundled sample asset paths are specified;
- subagent review checkpoints are consolidated.

## Open decisions before final agreement

No user-facing development decisions are currently open. Final user confirmation is still needed before implementation starts.
