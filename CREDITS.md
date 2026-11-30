# Credits

## Concept
- Game-hub idea inspired by Phonics & Stuff (https://phonicsandstuff.com/games). No assets or code were copied.

## Code and libraries
Kotlin, Jetpack Compose, Material 3, Navigation, Lifecycle, Room, DataStore (Google, Apache 2.0);
Hilt / Dagger (Google, Apache 2.0); Retrofit and OkHttp (Square, Apache 2.0);
kotlinx.serialization and kotlinx.coroutines (JetBrains, Apache 2.0).

## Content
- Word families on the flashcards use the Datamuse API (https://www.datamuse.com/api/), acknowledged as its documentation asks.
- Word packs (`content/word_pack.json`), the flashcard and story word lists, and the blending words are original to this project.
- Words are paired with Unicode emoji, rendered by the device's own emoji font.
- Sound effects (`res/raw/*.wav`) are synthesised by `tools/generate_sounds.py`; no third-party audio.

## Art
- Sound It Out picture cards (`blend_*.png`), the bird characters and the game covers are original illustrations
  made for this project.
- **TO COMPLETE BEFORE SUBMISSION:** state who made or where you got the game cover images you supplied
  (`cover_*`), and the licence.

## Audio
- **TO COMPLETE BEFORE SUBMISSION:** state the source and licence of the 39 phoneme recordings in
  `res/raw/` (`a.mp3` … `wh.mp3`, `long_*.mp3`), and say that they were trimmed to the sound alone.
