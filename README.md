# Phonics Garden 🌱

An Android app that helps children aged about 3–6 learn letter sounds. Short games, a soundboard,
word flashcards and read-along stories, wrapped in a calm sky-and-garden theme. Every sound a child
masters grows a flower.

Built for **CP3406 / CP5307 Assignment 3** with Kotlin, Jetpack Compose and Material 3.

[![CI](https://github.com/wintwah-lwin/phonicsgarden/actions/workflows/ci.yml/badge.svg)](https://github.com/wintwah-lwin/phonicsgarden/actions/workflows/ci.yml)

## What's in the app

| Tab | What the child (or grown-up) does |
|---|---|
| **Garden** | The home page: flowers show progress, and five games are one tap away. Before each game the child picks which sounds to practise (letters, digraphs such as *sh*, or long vowels) and whether play is a 10-question round or **Endless**. |
| **Learn** | Not games, so nothing is scored: a **Soundboard** of all 39 sounds, **Flashcards** with levels (short CVC words up to long-vowel words), and **Story Garden** read-alongs. |
| **Progress** 🔒 | For grown-ups: accuracy, which sounds to practise next, a **7 / 30 day history**, and a breakdown by activity. |
| **Settings** 🔒 | Phonics phase, sound, Reduce motion, daily play limit, word-pack download, and a "What we store" privacy screen with a confirmed delete. |

**Games:** Bubble Pop (hear a sound, pop the letter), Feed the Monster (hear a sound, feed the matching
picture), Tracing Garden (trace letters in stroke order), Sound It Out (hear *p… i… n*, pick the
picture) and Sound Match (see a letter, pick the sound).

**Blending slider:** flashcards and stories have a slider so a child can *physically* move along a word,
hearing each sound as the handle passes it, then the whole word when it reaches the end.

## Navigation

One `NavHost`, three nested graphs, type-safe `@Serializable` routes (Navigation 2.8):

```
GardenGraph  (start: Landing)
 ├─ Landing → SoundPicker(game) → BubblePop | FeedMonster | Tracing | SoundItOut | SoundMatch → RoundComplete
LearnGraph   (start: Learn)
 ├─ Learn → FlashcardSetup → Flashcards      Learn → StoryGarden
ParentGraph  (start: Stats, behind the parent gate)
 └─ Stats · Settings → Privacy
```

- The **bottom bar** switches between graphs and keeps each tab's back stack (`saveState` / `restoreState`).
- All moves go through `AppNavigator` (`ui/navigation/`), so the back-stack rules live in one place:
  starting a game *replaces* the sound picker, finishing a round *replaces* the game with the result,
  and Back never lands inside a finished game.
- Screens never see the `NavController`; they get plain callbacks, which keeps them previewable and testable.
- Screen changes are short fades only, so nothing slides or zooms for children who use Reduce motion.

## Architecture

```
Compose screen ─► ViewModel (StateFlow) ─► Repository ─► Room · DataStore · Retrofit
```

- `engine/`: plain Kotlin game logic with no Android imports (challenge generators, mastery scheduling,
  trace validation, slider tracking, activity trends). Most unit tests live here.
- `data/`: Room entities, DAOs and migrations, Retrofit API, repositories (interfaces + implementations).
- `di/`: Hilt modules bind repository interfaces, so ViewModels are tested with fakes.
- `ui/`: Compose screens with state hoisted into stateless `*Content` composables (UI-testable without Hilt).
- `util/`: `Speaker` (text-to-speech / recorded phonemes) and `SoundEffects` (SoundPool) behind interfaces.

### Data (Room, schema v4)

| Table | Holds |
|---|---|
| `graphemes`, `words` | Teaching content (seeded, and extended by downloaded word packs) |
| `attempts` | Each answer a child gave |
| `mastery` | Leitner box per sound, which decides what appears more often |
| `daily_activity` | **Per-day history**: answers, correct, sounds heard and time played, per activity |
| `downloaded_stories`, `downloaded_flashcards` | Extra stories and flashcard words fetched from the online content packs, kept for offline use |

Migrations are in `data/local/Migrations.kt` and tested against the exported schemas in `app/schemas/`.
`1→2` rebuilt the word table; `2→3` added `daily_activity` and rolled existing attempts up into it; `3→4` added the two online-content tables.
Deleting progress clears all of it in one transaction.

### Internet API

Three public JSON files in this repository are fetched with **Retrofit + kotlinx.serialization**:
`content/word_pack.json` (words and pictures), `content/stories.json` and `content/flashcards.json`.

- **Validated on the device, never trusted.** Words, stories and flashcards pass strict checks before they
  are stored (plain letters and punctuation only, picture-only emoji, ids that cannot replace built-in
  stories, flashcard tiles that must spell the word and be sounds the app can play).
- **Cached in Room**, so everything works offline. A pack with nothing usable in it never wipes what is stored.
- **Merged with the built-in content** by `ContentRepository`, which is what the Learn screens read.
- **Resilient:** each pack is fetched independently (one failing does not stop the other), with short
  timeouts and an HTTP cache that revalidates by ETag, so unchanged files are not downloaded again.
- Checked at app start, and on demand from Settings. Nothing about the child is ever sent.

To publish new content, edit the JSON files, push to `main`, and the app picks them up on its next check.
`ContentFilesTest` fails if a published file would be rejected by the app.

**Word families (Datamuse).** When a grown-up switches on *Word families (online)* in Settings, a flashcard
also shows words that end the same way (card "cat" shows bat, hat, mat). The app asks the
[Datamuse API](https://www.datamuse.com/api/) with a spelling pattern such as `*at`; only the card's word
is sent, never anything about the child. An open dictionary cannot be assumed to be child-safe, so
`engine/WordFamily.kt` keeps only short, common, plain-letter words made of playable sounds, drops a
blocklist, and everything is off by default. If the service is down the card works as before.
Datamuse is free, needs no key and is limited to 100,000 requests a day; its documentation says an API key
will be required from 1 February 2027.

## Ethics and privacy by design

- No accounts, ads, analytics or tracking; progress is stored on the device only (backups off)
- Parent gate in front of Progress, Settings and Privacy; it re-locks as soon as the adult leaves
- Gentle feedback: no buzzers, countdowns, streaks or guilt. A finished round always earns at least one star
- A grown-up-set daily limit counts only time with a game on screen and ends play kindly, never mid-question
- Reduce motion, tap alternatives to dragging, and TalkBack descriptions throughout

## Testing

| What | Command | Covers |
|---|---|---|
| **Unit tests** (JVM) | `./gradlew testDebugUnitTest` | Game engine, every ViewModel with fake repositories, repository logic against a fake DAO, content validation, and the **API layer against a MockWebServer** (success, bad data, HTTP errors, offline) |
| **Coverage report** | `./gradlew createDebugUnitTestCoverageReport` | JaCoCo HTML in `app/build/reports/coverage/test/debug` |
| **GUI + database tests** (emulator/device) | `./gradlew connectedDebugAndroidTest` | Compose UI tests for each screen, **Room migration tests** (2→3→4), in-memory DAO tests, and the real navigation graph (`NavigationGraphTest`) |

### Continuous integration

`.github/workflows/ci.yml` runs on every push and pull request: unit tests with coverage, lint and a
debug build (reports and the APK are kept as artifacts), then the emulator tests as a second job.

## Build and run

1. Open the project in Android Studio (JDK 17) and let Gradle sync.
2. Run the `app` configuration on a device or emulator (API 26+). Text-to-speech needs a voice installed.
3. To publish new content, edit `content/word_pack.json`, `content/stories.json` or `content/flashcards.json`, bump its `version`, and push to `main`.

## Project history

Developed in small commits on `main`; see the commit log for how each feature grew (sound picker,
digraphs and long vowels, Sound It Out, Sound Match, flashcards, Learn tab, blending slider, per-day history).

## Use of AI

> **To be completed by the author before submission.** Describe which tools were used, for what
> (for example drafting code and tests, generating illustrations), what was changed or rejected, and how
> the output was checked. The assignment's AI-use declaration must match this.

## Credits

See [CREDITS.md](CREDITS.md).
