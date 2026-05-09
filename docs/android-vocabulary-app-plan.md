# EchoWord Android Vocabulary App Plan

## Status

Accepted planning baseline after interview round 7. This document records the agreed direction and implementation plan for the MVP.

## Inputs

- Repository: a newly created single-module Android app under `:app`.
- Algorithm reference: `/Users/wenkai/workspace/anki/docs/anki-memory-algorithm-porting.md`.
- Product goal: an Android vocabulary app focused on memorizing words with Anki-like FSRS scheduling.

## Confirmed decisions

| Area | Decision |
| --- | --- |
| MVP scope | Review-only learning loop. The app should focus on studying an existing/imported vocabulary set, not full dictionary/wordbook management. |
| Word source | Bundled sample word data and ZIP package import containing `words.csv` and optional `audio/`. |
| Initial card kinds | `word_to_meaning`, `meaning_to_word`, `audio_to_word`, `cloze_example`. |
| Scheduling fidelity | Anki-like: FSRS default parameters, learning/relearning steps, 4 AM day rollover, revlog, interval display, and simplified same-word burying where useful. |
| Android architecture | Jetpack Compose + MVVM + Room. |
| CSV schema | Fixed fields with audio support: `word`, `phonetic`, `meaning_cn`, `meaning_en`, `example`, `cloze`, `audio_uri`, `tags`. |
| CSV missing fields | Import any row with a `word`; generate only the card kinds that have enough data. |
| Audio cards | `audio_to_word` uses `audio_uri` from CSV or bundled data. |
| Cloze cards | `cloze_example` uses an explicit CSV/bundled-data `cloze` field rather than automatic sentence replacement. |
| Card generation | Generate all selected card kinds that are available for each word. |
| Duplicate words | Import UI should ask how to handle duplicates. |
| Daily limits | `newPerDay = 20`, `reviewsPerDay = 200`. |
| Learning ahead | `learnAheadSeconds = 1200`. |
| Desired retention | `0.9`. |
| Same-word bury | Default on, user can disable it in settings. |
| Settings scope | Basic scheduler settings: daily limits, desired retention, and same-word bury. |
| Review fuzz | Implement Anki-like deterministic review interval fuzz. |
| FSRS implementation | Pure Kotlin port of FSRS formulas with golden tests against reference values. |
| First review state | Implement and test the no-history FSRS initialization branch for all four ratings. |
| Audio storage | Import audio by copying selected/local audio resources into app-private storage. |
| Audio import package | Import ZIP packages containing `words.csv` and `audio/`; `audio_uri` uses relative paths. |
| Cloze syntax | Anki-style `{{c1::...}}`; question hides the cloze text, answer shows the full sentence. |
| Cloze semantics | Generate one `cloze_example` card per cloze ordinal (`c1`, `c2`, ...). Do not support cloze hints in MVP. |
| Minimum SDK | Keep the current `minSdk = 34`. |
| Statistics | Basic progress: today counts, learned words, review count, and streak. |
| Import feedback | Summary only after import: imported/skipped/failed counts. |
| Deck scope | Single global word pool and single global review queue. |
| Word list | Add a read-only word list to confirm imported words. |
| Dependency strategy | DataStore, Navigation Compose, KSP, and platform APIs for ZIP/CSV/audio unless revisited. |
| Config storage | DataStore Preferences. |
| Plan review | Ask a `claude-opus-4.7` subagent to critique the plan before implementation starts. |
| ZIP validation | Strict safe validation internally, with summary-only UI feedback. |
| Duplicate update | Preserve existing renderable card progress, add newly available cards, and mark newly unrenderable cards inactive without deleting progress. |
| Duplicate choice | Ask per import; do not remember a default duplicate action. |
| Card IDs | Immutable after creation; updates must not recreate cards or change fuzz seeds. |
| Review cap | `reviewsPerDay` limits only Review cards, not intraday learning cards. |
| Answer reveal | All card kinds require manual "show answer" before rating. |
| Audio playback | `audio_to_word` cards autoplay when shown and provide a replay button. |
| Bundled audio | Copy bundled sample audio to app-private storage on first load for the same playback path as imported audio. |
| Settings changes | Apply to the next study session; do not rebuild an active session queue. |
| Timezone policy | Store the collection creation timezone and use that timezone with 4 AM rollover for due-day calculations. |
| Room migrations | During development, destructive migration is acceptable; before release, replace it with explicit migrations. |
| UI language | Simplified Chinese. |
| Git workflow | Superseded by the development guide: implementation may auto-commit coherent user-visible feature slices on the current branch. |
| Test workflow | Do not run the full test suite unless explicitly requested. |

## Proposed MVP user experience

1. On first launch, initialize app config and make bundled sample words available.
2. Home screen shows today's learning/review counts and a primary "Start" action.
3. Import screen lets the user import a ZIP vocabulary package into the local database, including optional audio and explicit `cloze` fields.
4. Study session shows one card at a time:
   - question side first;
   - answer reveal action;
   - `audio_to_word` cards autoplay and offer replay;
   - four Anki-style buttons: Again, Hard, Good, Easy;
   - each button displays the next interval label when available.
5. The app updates the card schedule and writes a revlog entry after every answer.
6. The next card is selected from the local queue until today's session is done.

## Proposed screen set

| Screen | Purpose |
| --- | --- |
| Home | Daily counts, start session, import entry point, basic progress summary. |
| Study | Card question/answer flow, audio playback if applicable, rating buttons. |
| Import | ZIP package picker/import flow and summary result. |
| Word list | Read-only list of imported words for confirmation. |
| Settings | Daily limits and scheduling preferences that are safe to expose in MVP. |

## Proposed package/layer structure

```text
studio.pocket.echoword
  data/
    db/           Room database, entities, DAOs, migrations
    import/       ZIP/CSV parsing, audio extraction, bundled sample loading
    repository/   Word/card/revlog/config repositories
  domain/
    model/        Word, Card, ReviewLog, scheduler enums
    scheduler/    FSRS implementation, Anki-like state machine, queue builder
    time/         4 AM rollover and due-day calculations
  ui/
    home/
    study/
    import/
    settings/
    theme/
```

## Proposed local data model

Room should keep the Anki concepts that affect scheduling, while simplifying everything else.

| Entity | Key fields |
| --- | --- |
| `WordEntity` | `id`, `word`, `phonetic`, `meaningCn`, `meaningEn`, `example`, `cloze`, `audioUri`, `tags`, `createdAt`, `updatedAt` |
| `CardEntity` | `id`, `wordId`, `cardKind`, `ctype`, `queue`, `due`, `intervalDays`, `easeFactor`, `reps`, `lapses`, `remainingSteps`, `stability`, `difficulty`, `desiredRetention`, `decay`, `lastReviewTime`, `customData`, `isActive`, `clozeOrdinal`. `easeFactor` is retained for Anki-style compatibility/revlog semantics, not as the primary FSRS scheduling input. |
| `RevlogEntity` | `id`, `cardId`, `rating`, `interval`, `lastInterval`, `factor`, `takenMillis`, `reviewKind` |
| DataStore Preferences | `collectionCreatedAt`, `collectionTimezone`, `rolloverHour`, `newPerDay`, `reviewsPerDay`, `desiredRetention`, `sameWordBuryEnabled`, `learnAheadSeconds`, learning step settings |

## Proposed scheduler behavior

- Use FSRS-6 default parameters from the reference document.
- Default desired retention: `0.9`.
- Daily limits: 20 new cards and 200 review cards.
- `reviewsPerDay` applies only to Review cards. Intraday learning cards remain due even if the review limit is reached.
- New card learning steps: `[1, 10]` minutes.
- Relearning steps: `[10]` minutes.
- Day boundary: local time, 4 AM rollover.
- Store the collection creation timezone and compute scheduler days using that timezone plus the 4 AM rollover.
- Learn-ahead window: 1200 seconds.
- Queue priority:
  1. due intraday learning cards;
  2. due interday learning cards;
  3. due review cards;
  4. new cards up to the daily limit.
- Support the four Anki ratings: Again, Hard, Good, Easy.
- Persist every answer to `revlog`.
- Implement Anki-like deterministic review interval fuzz to avoid long-term due-date clustering.
- Keep card IDs immutable after creation so fuzz seed and revlog history remain stable.
- Keep a simplified same-word bury rule for multi-card words: once a word appears in a day, avoid showing another card from the same word that day unless the user disables it in settings.

## Implementation phases

### Phase 1: Android foundation

- Convert the generated app into a Kotlin/Compose app if needed.
- Add Room, lifecycle/ViewModel, Navigation Compose, and coroutine dependencies.
- Create one `MainActivity` hosting Compose navigation.
- Establish the package structure above.

### Phase 2: Persistence and import

- Define Room entities, DAOs, database, and repositories.
- Add bundled sample vocabulary loading.
- Copy bundled sample audio to app-private storage on first sample load so imported and bundled cards share the same playback path.
- Add ZIP import support. Each import package should contain `words.csv` and optional audio files under `audio/`.
- Add CSV parsing for `word`, `phonetic`, `meaning_cn`, `meaning_en`, `example`, `cloze`, `audio_uri`, and `tags`.
- Add duplicate handling UI because imports should ask whether to skip duplicates, update existing words while keeping progress, or create duplicates.
- Copy referenced ZIP audio resources into app-private storage during import, then store the copied app-private path.
- Show only an import summary after processing: imported, skipped, and failed row counts.
- Generate all selected card kinds that have enough data:
  - `word_to_meaning`: requires `word` and at least one meaning field;
  - `meaning_to_word`: requires `word` and at least one meaning field;
  - `audio_to_word`: requires `word` and `audio_uri`;
  - `cloze_example`: requires `word` and explicit `cloze`.
- Create scheduling config defaults.

### Phase 3: Scheduler core

- Implement a pure Kotlin FSRS module with the FSRS-6 formulas from the reference document.
- Add golden-value tests that compare Kotlin outputs against reference values for first-review initialization, memory state updates, and interval calculation.
- Implement Anki-like card states: New, Learn, Review, Relearn.
- Implement queue building, due calculations, day rollover, and revlog writes.
- Add focused unit tests for FSRS formulas, state transitions, due-day behavior, fuzz seed stability, and ZIP/CSV parsing.

### Phase 4: Study UX

- Build Home and Study screens.
- Render each selected card kind.
- Add answer reveal and four rating buttons with interval labels.
- Update the in-memory queue after each answer.

### Phase 5: Import/settings/polish

- Build ZIP package import UI.
- Add basic settings for daily limits, desired retention, and same-word bury.
- Add lightweight progress indicators and empty states.

## CSV import contract

MVP import should use a ZIP package:

```text
vocabulary.zip
  words.csv
  audio/
    abandon.mp3
    ...
```

`words.csv` should use these headers:

```csv
word,phonetic,meaning_cn,meaning_en,example,cloze,audio_uri,tags
```

Import behavior:

- `word` is the only universally required field.
- `tags` uses `|` as the in-field delimiter, for example `cet4|verb`.
- Rows missing data for a selected card kind are still imported, but that card kind is not generated for that word.
- Duplicate words should trigger an import-time choice instead of being silently skipped or overwritten. The choice is per import and is not remembered as a default.
- When updating an existing duplicate word, keep existing renderable card progress, add newly available card kinds, and mark cards inactive if the new data no longer allows them to render. Do not delete their progress.
- Card IDs must remain immutable after creation.
- `audio_uri` should be a relative path inside the ZIP, usually under `audio/`.
- Audio resources should be copied from the ZIP into app-private storage during import; cards should play the app-private copy.
- `cloze` should use Anki-style cloze syntax such as `I {{c1::abandon}} the plan.`.
- For cloze cards, the question side hides the cloze text and the answer side shows the full sentence.
- If a cloze field has multiple ordinals, generate one `cloze_example` card per ordinal. MVP should not support cloze hint syntax like `{{c1::word::hint}}`.
- ZIP extraction must reject path traversal and only resolve normalized relative paths that stay inside the ZIP import root.

## Settings scope

MVP settings should expose:

- daily new card limit;
- daily review limit;
- FSRS desired retention;
- same-word bury toggle.

Settings changes apply when the user starts the next study session. An active study session should not rebuild its queue.

The following should stay internal in MVP unless revisited:

- learning steps;
- relearning steps;
- rollover hour;
- learn-ahead window;
- FSRS parameters;
- review fuzz internals.

## Statistics scope

MVP should show basic progress only:

- today's new/review/learning counts;
- learned word count;
- total review count;
- current streak.

Detailed charts, FSRS retrievability graphs, and history calendars are out of MVP.

## Dependency plan

- Use Kotlin, Jetpack Compose, Navigation Compose, lifecycle ViewModel, Room, KSP, coroutines, and DataStore Preferences.
- Use a small CSV parser/helper if it meaningfully reduces import edge cases; otherwise keep the parser local and focused.
- Use platform media playback first if it is enough for app-private audio files; add a media helper/library only if implementation complexity justifies it.
- Avoid Hilt in MVP unless dependency wiring becomes painful; manual construction or a small app container should be sufficient.
- During development, Room may use destructive migration to keep iteration fast. Before release, replace destructive migration with explicit migrations and exported schemas.

## Study interaction details

- Every card kind starts on the question side.
- The user must manually reveal the answer before rating.
- `audio_to_word` cards autoplay when the question appears and show a replay button.
- Ratings are always the four Anki buttons: Again, Hard, Good, Easy.

## Subagent critique response

The `claude-opus-4.7` planning critique identified several important risks. The plan now addresses the blocking items by specifying a pure Kotlin FSRS port with golden tests, first-review FSRS initialization, Anki-like cloze ordinal handling, strict ZIP path validation, stable card IDs, and duplicate-update semantics that preserve progress.

Explicitly deferred items:

- FSRS parameter training;
- SM-2 fallback and legacy Anki import;
- load balancer;
- leech tagging;
- undo;
- detailed stats and FSRS graphs.

## Open decisions before final agreement

No blocking product or architecture decisions are currently open. Final user confirmation is still needed before implementation starts.
