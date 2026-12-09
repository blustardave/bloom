# Bloom: notes for Claude

Read this first, then the top of `HANDOFF.md`. HANDOFF.md holds the build-by-build history (newest first) explaining why
things are the way they are; don't copy it here, and add an entry to it with every build.

## What this is
**Bloom** is a Jellyfin client for Amazon Fire TV (Fire OS 8, Android 11), styled after the Disney+ app. Native Kotlin +
Jetpack Compose (plain Compose foundation, no Material, no tv-material), Jellyfin SDK, Media3/ExoPlayer with the FFmpeg audio
decoder, Coil 3. A Mac app (Compose for Desktop, mouse-first) shares code through `shared/`; see `docs/MAC_PORT.md`.
Repo: `blustardave/bloom` (public). The name may still change before any public release.

## Working with the owner
- Not a developer. Plain English, no jargon. They test by installing builds on the Fire Stick, never by reading code.
- Feedback arrives as numbered lists. Answer point by point with the same numbers, say plainly what changed and why,
  and flag anything that's a guess or untested.
- Work in batches: change → push to `main` → wait for the GitHub Actions build → fix compile errors → reply with the
  version number and the install commands (in HANDOFF.md). Update HANDOFF.md with each build.
- Standing UI preferences: smooth, quiet, Disney+-like; small text; unobtrusive buttons; no pop-up labels; consistent
  alignment between screens. Anything jittery or flashing is a bug.

## Privacy: this repo is public
Never write personal details into the repo (code, docs, commit messages, screenshots): no names, IP addresses, server
addresses or details, library contents, titles or viewing habits. Keep those in the conversation only. Screenshot tests use
invented names and titles.

## Names that must not change
- applicationId / package is **`app.blush.tv`** on purpose (the app was called Blush until build 45). Changing it makes the
  Fire Stick treat Bloom as a different app: sign-in and settings lost.
- Also kept: the signing key `app/blush.keystore` (every build must install over the last), the prefs file "blush", Kotlin
  names (`BlushType`, `Blush.colors`, `BlushTheme`, the "Blush" accent).

## Building and versions
- **Local (owner's Mac):** Android Studio is installed; the SDK is at `~/Library/Android/sdk` (`local.properties`, gitignored).
  Use Android Studio's Java: `export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"`, then
  `./gradlew assembleRelease` (about 2 min). Use this to check code compiles before pushing.
- **`scripts/firestick.sh`** builds locally and installs on the Fire Stick in one go (connect → build → `adb install -r` →
  `cmd package compile -m speed`). The stick's address is `firestick.ip` in `local.properties`, never in the repo. On
  "No route to host" it runs `adb kill-server` and retries once.
- Local builds are named `0.3.N-local` (Settings shows it). The script passes `-PbloomLocalBuild=N` = the newest GitHub run
  + 236 (or the stick's versionCode if higher), so it installs over a CI build and the next CI build installs over it. Only
  CI sets `BLOOM_BUILD`; a plain `./gradlew assembleRelease` gets versionCode 1 (won't install over anything).
- **`scripts/logs.sh`** reads Bloom's log from the stick over adb (tag `Bloom`): every new Recent-errors entry (as it
  happens) and crashes. Use it instead of asking the owner for photos. `-f` follows live, `--restart` relaunches Bloom
  (closes it on the TV) so it repeats the saved crash and the newest 30 saved errors at start-up, `--all` shows every tag
  from Bloom's process. The stick's log is only 256 KB and fills with system noise, so read it soon after the problem.
  Logs contain server addresses and titles: keep them in the conversation, never in the repo.
- adb from Claude's own shell is blocked by macOS Local Network privacy ("No route to host" although ping works). Fix:
  start adb's server from Terminal (`open -a Terminal scripts/firestick.sh`, or any adb command run in Terminal); once that
  server is running, the script also works from Claude's shell. Don't `adb kill-server` from Claude's shell then.
- **CI:** every push to `main` builds (`.github/workflows/build.yaml`, only the apps whose files changed). APK
  `bloom-release.apk` goes to the `latest` release. Read failures with
  `gh api repos/blustardave/bloom/actions/runs --jq '.workflow_runs[0]'`, then
  `gh api repos/blustardave/bloom/actions/jobs/<id>/logs | grep -E '^.{29}e: '`.
- **Versions:** versionCode = build number = Actions run number + 236. versionName = `0.3.<build − 83>` (`series` /
  `seriesStart` in `app/build.gradle.kts`). Settings shows "Bloom 0.3.N": when a fix "didn't work", first confirm which
  version is installed.
- Screenshot tests (Robolectric, `app/src/test/.../PromptShots.kt`; `:desktop:shots`) are pushed by CI to the `shots` branch.
- **Measuring speed on the stick:** `adb shell dumpsys gfxinfo app.blush.tv reset`, do the moves (one `adb shell 'input keyevent 22; …'`
  so timing comes from the stick), then `dumpsys gfxinfo app.blush.tv framestats`. For what the main thread does, `atrace
  --async_start -a app.blush.tv gfx view input sched …` / `--async_stop` (Bloom is profileable, so Compose's sections show).
- **Driving the stick with `adb shell input keyevent`:** take a screenshot first (`adb exec-out screencap -p > x.png`) and
  after every few presses. Bloom may open on "Who's watching?" instead of Home, where Down + OK is **Switch server**, which
  forgets the server (happened 9 Dec 2026). Never press OK without seeing what has focus. Each key press takes ~1 s over Wi-Fi.

## Code map
TV app: `app/src/main/java/app/blush/tv/`
- `BlushApplication.kt` (Coil set-up, builds `Repo`), `MainActivity.kt`, `CrashLog.kt` (crash shown on next launch).
- `data/AndroidPrefs.kt`: SharedPreferences behind `Store`'s `Prefs` interface.
- `playback/Playback.kt`: device profile (`profile`), playback info, stream URL, progress reporting, `stopConversion`.
  `playback/AudioSink.kt`: `AudioMode` + renderers that can force on-device audio decoding (speed changes, previews).
- `ui/App.kt`: `BlushApp`, screen switching (new screen fades over the old) + crash screen. `ui/AppState.kt`: `Route`
  stack, per-session memory (search text, library filters, grid feeds). `ui/Perf.kt`: statistics overlay.
- `ui/SideRail.kt`: despite the name, the **top navigation bar** (`NavBar`, `NavBarHost`, `TopBar`, `WithRail`) and the
  layout constants `RailWidth`, `ContentStart`, `ContentEnd`, `PageTop`.
- `ui/home/`: `HomeScreen.kt` (`HomeModel`, rows, `HoverPosterTile`), `Hero.kt` (banner: `HeroBackdrop`, `HeroBlock`,
  `Dots`), `Preview.kt` (`PreviewController`, `PreviewVideo`), `Chips.kt` (chip and numbered tiles).
- `ui/details/`: `DetailsScreen.kt` (banner shares `components/BannerInfo.kt` with Home; tabs), `PersonScreen.kt`.
- `ui/browse/`: `LibrariesScreen.kt`; `LibraryScreen.kt` (library with toolbar/filters, `WatchlistScreen`, `CategoryScreen`
  for "View all", `PagedGrid`, `WindowGrid`, `GenreRows`).
- `ui/search/SearchScreen.kt`: on-screen keyboard, suggestions, voice search, results.
- `ui/player/`: `PlayerScreen.kt`, `Prompts.kt` (skip intro / credits prompts), `Subtitles.kt` (`SubtitleText`: ExoPlayer
  cues, SRT fetch), `SubtitleLook.kt`.
- `ui/settings/SettingsScreen.kt`. `ui/auth/AuthScreens.kt` (server, profiles, sign-in, `Wordmark()`).
- `ui/components/`: `Components.kt` (`FocusSurface`, `RemoteImage`, `PosterCard`, `LiteTile`, `TitleCard`, buttons,
  `LogoImage`, `LoadingDots`, `fadeInOver`, `fadeInOnAppear`), `Panel.kt` (`SidePanel`, dropdowns), `ConfirmDialog.kt`
  (`ConfirmDialog`, `PopupPanel`, `TileMenu`), `Blur.kt` (`BlurredImage`), `Focus.kt` (`FocusMemory`), `Scrolling.kt`
  (`PivotScroll`), `BannerInfo.kt`.
- `ui/theme/Theme.kt`: Manrope font, text sizes (`BlushType`). Logo art: mipmaps, `drawable-*/banner.png`,
  `drawable-nodpi/bloom_wordmark.png` (source SVGs not in the repo).

Shared: `shared/src/` (same package names, so imports look the same)
- `jvmShared/kotlin/app/blush/tv/` (Android + Mac, needs the JDK/Jellyfin SDK): `data/Repo.kt` (every server call: browse,
  search, images, favourites, watched, `resume()`, `moreLikeThis()`, segments, `previewSource()`), `data/Store.kt`
  (settings), `data/ErrorLog.kt` (`logged { }` = `runCatching` that records failures; `echo` hook → logcat on the TV), `data/HomeCache.kt`,
  `data/FilteredPager.kt`, `ui/Format.kt`.
- `commonMain/kotlin/app/blush/tv/`: `ui/theme/Colors.kt` (accents, backdrops, `Blush.colors`), `ui/components/Icons.kt`,
  `ui/CategorySpec.kt`, `ui/player/SubtitleLayer.kt` (subtitle renderer, SRT parser), `playback/Languages.kt` (`TrackPick`),
  `data/SurpriseOptions.kt`.

Mac app: `desktop/src/main/kotlin/app/blush/desktop/` and `desktop/mac/` (packaging).
Docs: `docs/AUDIT.md` (performance/bug audit), `docs/HOME_ROWS.md` (Home scrolling design, keep it), `docs/MAC_PORT.md`.
`docs/HERO_SPEC.md` and `docs/STRIPPED.md` describe a temporary strip-down in Nov 2026; the banner and screens are back.

## Pitfalls learned the hard way
- Inside composables, the parameter `app` shadows the `app.blush.tv` package: use imports, never fully-qualified
  `app.blush.tv.…` names (this broke builds 42, 47 and 229).
- An `inline` function from `shared` can't be used by `app` unless shared's Android half targets JVM 11 (build 256).
- The SDK needs SLF4J at runtime (`slf4j-api` + `slf4j-nop` are bundled); without it connecting fails.
- ExoPlayer may only be touched on the main thread; read position etc. before launching background reports.
- Back: act on **key-up** when handling it inside a panel. Acting on key-down lets the key-up reach the screen's
  `BackHandler` too (that hid the player's controls and lost focus).
- Focus moving between two children briefly reports "no focus" on their parent unless the parent is a `focusGroup()`.
- A TextureView inside a layer drawn at alpha 0 never gets its surface: keep it at a tiny alpha while it must render.
- Animations: read animated values in `layout`/`graphicsLayer`/draw lambdas, not in composition, or every frame rebuilds
  the UI (main source of jitter on the Fire Stick). Avoid off-screen compositing layers (`Offscreen`, `DstIn` masks) on lists.
- Requesting focus right after data loads fails until the item has been drawn: retry for a few frames.
- A screen with nothing focusable traps the remote in the nav bar: empty states need a focusable button.
- Surround audio on stereo outputs must be converted to stereo by the server (audio only); decoding DTS/TrueHD on the
  device stutters.
- Fire OS caches launcher tiles and ignores `android:banner` for sideloaded apps; uninstall/replug before judging icons.
- Fire Stick blur doesn't work below Android 12: use pre-blurred images (`BlurredImage`), not `Modifier.blur`.
