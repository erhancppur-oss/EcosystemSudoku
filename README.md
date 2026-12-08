# EcoSystem Sudoku

Android puzzle game by Maximasoft (`com.maximasoft.ecosystemsudoku`). Kotlin + Jetpack Compose, Canvas-drawn art and effects, Room + DataStore, AdMob.

Sudoku with nine species instead of digits, plus one extra rule: a predator and its direct prey may never be orthogonally adjacent
(Caterpillar–Clover, Rabbit–Berry, Frog–Caterpillar, Snake–Frog, Fox–Rabbit, Eagle–Snake).

## Build
```powershell
$env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"
.\gradlew testDebugUnitTest      # generator: both rules, unique solutions, logic grading, hints
.\gradlew bundleRelease          # signed with upload.jks / keystore.properties (git-ignored)
```
Release builds still use Google's **test** AdMob ids. Pass the real ones with
`-PADMOB_APP_ID=... -PADMOB_BANNER=... -PADMOB_INTERSTITIAL=... -PADMOB_REWARDED=...` or change the defaults in `app/build.gradle.kts`.

## Layout
- `game/` – species & food chain, grid geometry, backtracking solver (MRV + incremental masks), generator, singles-based logic solver, hints
- `ui/game/` – ViewModel, board Canvas, effects engine (spring bounce, ripple, particles, predator alert, vine bloom, victory)
- `ui/art/SpeciesArt.kt` – the nine species as vector paths
- `audio/SoundFx.kt` – all sounds synthesized at first launch into SoundPool
- `ads/AdsManager.kt` – UMP consent, banner, natural-break interstitial, rewarded hints
- `store/` – listing texts and art (`python tools/make_store_art.py`)

Debug builds only: long-press the Whisper button to fill the board except one tile (for testing the victory screen).
