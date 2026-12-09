# Bloom: handoff notes

Read this first in a new session. It's the source of truth for where the project stands. The top half is the
current state; everything under **Change history** is a build-by-build log (newest first) explaining why things
are the way they are.

## What this is

**Bloom** (called Blush until build 45; the name may change again before any public release) is a Jellyfin
client for Amazon Fire TV (Fire OS 8, Android 11), styled after the Disney+ app. Native Kotlin + Jetpack Compose
(plain Compose foundation, no Material, no tv-material), Jellyfin SDK 1.8.12, Media3/ExoPlayer, Coil 3.

Repo: `blustardave/bloom`. Package/applicationId is still **`app.blush.tv`** on purpose (changing it would make
the Fire Stick treat Bloom as a different app: sign-in and settings lost). Kotlin names (`BlushType`,
`Blush.colors`, `Theme.Blush`, the "Blush" accent colour) are also left as they are.

## Working with the owner

- Not a developer. Explain plainly, no jargon; they test by installing builds, never by reading code.
- They send numbered lists of feedback after testing on the Fire Stick. Answer point by point with the same
  numbers, say plainly what was changed and why, and flag anything that's a guess.
- Work in batches: change → push → wait for the GitHub Actions build → fix compile errors → reply with the version
  number and the install commands below. Keep this file updated with each build.
- **This repo is public.** Never write personal details into it (names, addresses or IPs, server details, what's in the
  owner's library or what they watch). Keep those in the conversation only.
- Things they've asked for as standing preferences: smooth, quiet, Disney+-like UI; small text, unobtrusive
  buttons; no pop-up labels; consistent alignment between screens; anything jittery or flashing is a bug.

## Building, versions and installing

- **Local builds work on the owner's Mac** (since 9 Dec 2026): Android Studio + SDK installed, `local.properties` points at
  `~/Library/Android/sdk`. With `JAVA_HOME` set to Android Studio's Java (see CLAUDE.md), `./gradlew assembleRelease` builds
  in about 2 minutes, so compile errors can be caught before pushing. `scripts/firestick.sh` builds and installs on the
  Fire Stick in one go, as `0.3.N-local` (see CLAUDE.md). (Cloud sessions still can't compile: no Google Maven access.)
- **GitHub Actions builds every push to `main`** (`.github/workflows/build.yaml`): read the job log for `e: ` lines. Useful:
  `gh api repos/blustardave/bloom/actions/runs --jq '.workflow_runs[0]'`, then
  `gh api repos/blustardave/bloom/actions/jobs/<id>/logs | grep -E '^.{29}e: '`. The log also prints
  `aapt2 dump badging` (package, version, icon/banner) in the "Show what the APK declares" step.
- APK: `bloom-release.apk` on the `latest` release (the old `bloom-apks` artifact is gone). Signed with `app/blush.keystore` (password
  `blushblush`), so every build installs over the last.
- **Versions:** versionCode = **build number = Actions run number + 236** (the repo was recreated on 23 Nov 2026 and its
  runs restarted at 1; "run N" earlier in this file means build N). versionName = `0.3.<build − 83>`, set in
  `app/build.gradle.kts` (`series` / `seriesStart`). Settings shows "Bloom 0.3.N" next to its heading: when a fix
  "didn't work", first confirm which version is installed.
- **Fire Stick**, from Terminal on the owner's Mac, APK saved straight into Downloads (the owner knows the Fire Stick's
  address; it isn't kept in this public repo):
  ```
  ~/Library/Android/sdk/platform-tools/adb connect <fire-stick-ip>
  ~/Library/Android/sdk/platform-tools/adb install -r ~/Downloads/bloom-release.apk
  ~/Library/Android/sdk/platform-tools/adb shell cmd package compile -m speed -f app.blush.tv
  ```
  The last line compiles the app ahead of time (much smoother scrolling); it's undone by every install, so always
  include it. "No route to host" although ping works = macOS Local Network privacy: `adb kill-server`, then connect
  again ("Always allow" on the TV). The home-screen tile can be cached: unplugging the Fire Stick for 10 s refreshes it.
- **Mac app** (from build 237): `Bloom-mac.zip` on the `latest` release (https://github.com/blustardave/bloom/releases/tag/latest),
  built on the Linux runner (see `docs/MAC_PORT.md`). Unzip, drag Bloom to Applications, first open via Privacy & Security → Open Anyway.
- **Home-screen tile:** settled as a square icon in a grey 16:9 box. Fire OS ignores `android:banner` for
  sideloaded apps; using a wide image as the icon hid the app from the home screen entirely (build 37).
- The owner's Jellyfin server runs on another computer on the home network (port 8096).
  The Android TV emulator on the Mac was used before the Fire Stick arrived; it's a poor test of performance/audio.
- Diagnostics in the app: the player's ⋮ → **Playback info** (how it's playing, codecs, decoders, dropped frames,
  speed); crashes are saved and shown on next launch ("Bloom crashed last time"). Ask for photos of either.

## Code map and pitfalls

Both live in `CLAUDE.md` (code map checked against the files on 9 Dec 2026). Keep them up to date there, not here.

## Current state and open items (as of build 261 / app 0.3.178, 9 Dec 2026)

- Latest: build 261 records pictures that fail to load (Settings → About → Diagnostics → Recent errors). None seen in the
  owner's sessions on 9 Dec; read `scripts/logs.sh` when the owner next reports a missing picture.
- 9 Dec: focus workarounds replaced (see newest change-history entry). Owner's priority list, in order: (b) laggy Home tile
  navigation, (a) responsiveness app-wide, (c) general performance, (d) bug fixes, (e) changes/additions.
- Build 259 (Home row no longer re-measured on every Left/Right, AUDIT P3 groundwork) is untested on the stick; see its
  entry for what to watch for.
- Agreed plan (24 Nov): Fire TV first. Step 1 (stop hiding errors) done in 257. Step 2: replace the focus workarounds
  (300 ms watchdog in `WithRail`, "retry requestFocus" loops) one per build, guided by the Recent errors log. Later: Home
  wide tile as an overlay, one long-lived preview player.
- Mac app paused: built only when the workflow is run by hand with "Build the Mac app" ticked.
- Offered, not chosen: "More like this" improvements (prefer unwatched, learn from history, use ratings); player extras
  (trickplay thumbnails, chapters, zoom/aspect, audio sync offset, "Still watching?"); "play HDR as SDR".

## Change history (newest first)

### Next CI build (0.3.209+): feedback round (library wide tiles, featured, nav pill, HDR flash, Home feel, Surprise me, speed)

- Library wide tiles: as tall as the posters beside them, the whole 16:9 picture (about 2.7 posters across) over three places;
  a full row with one spreads the spare room between its titles. Caption is name, year and score (no story text).
- Featured films: today's saved set is shuffled each time Home opens and a fresh random set is added after it (it always used
  to start on the same film all day).
- Nav pill: the Search circle / profile ring light up as the cursor arrives (driven by its position), not when the remote moves.
  Leaving the bar on Search or Settings fades the cursor where it is; once faded it is moved to that circle, so coming back
  starts there with no jump.
- Player: leaving after HDR (or a matched refresh rate) hides the video, switches the TV back and waits for the display to change
  (up to 0.7 s, 1.5 s for a refresh rate) before going back, so the details page no longer flashes black. The flash when HDR
  starts is the TV switching mode and can't be avoided by an app.
- Home speed (measured on the stick with atrace / SurfaceFlinger --latency):
  - Compose's prefetch takes the first frames after an idle screen for "idle" frames with no deadline, and built whole rows in
    one go (~100 ms each) mid-slide. RowsAhead now only builds while the page has been still for StillMs (220 ms), always two
    rows below and one above (two above after moving up), with nested = 9 tiles; a loop in HomeScreen calls resume().
  - The banner progress bar ticked every frame and the stick can't redraw part of the screen, so the whole screen was redrawn 60
    times a second on the banner (GPU ~15 ms a frame). It now ticks 10 times a second (HeroTickMs).
  - After both: banner → Continue watching → rows present every frame at 17 ms. Sideways along a poster row still has a 50–150 ms
    hitch on some presses (RenderThread 16–21 ms a frame while a row slides; first press after resting on a previewing tile is
    the worst). Library grid and details pages measured smooth.
  - Long glides (banner → Continue watching) take up to ~1.5x longer than one row so they read as a slide.
- Surprise me: a panel filling the end of Home. Fanned posters from Repo.surpriseBatch (12 that fit the options), OK spins the
  middle card through them slowing to the pick, then the pick fills the panel (backdrop, logo, details, story) with Play, Details,
  Pick another and Options. Pick and batch live on HomeModel.

### Next CI build (0.3.200+): owner's feedback round (wide tiles, fast scrolling, nav dot, numbered row)
- Library wide tiles (`layoutGrid`, `FeatureTile`): the thumbnail (else backdrop, else poster; `onError` moves to the next, so a
  failed picture never leaves a blank tile), shown whole at 16:9 across two places with the name, year · score and the start of
  the story in the height left over (no cropping). About every other row (`r - lastWideRow >= 2`), or the very next row when that
  title scores 8.2+ (`FeatureBackToBack`). Seen on the stick: thumbnails, back-to-back rows. The 16:9 layout is NOT yet seen.
- Library: Left from "All" (first option of the bar) is cancelled; it used to drop onto the grid and slide it a row.
- Nav bar (`SideRail.kt`): on Search or Settings, leaving the bar sends the cursor off the pill towards that circle
  (`circleHome`), and re-entering snaps it there, so it no longer jumps from the last name scrolled to. NOT yet tested.
- Numbered row (`NumberedTile`): the place with the remote grows into its wide picture (`NumWideWidth`, 16:9 at its height) using
  the poster rows' `RowOpen` (later places drawn shifted right); from the row above it extends the last fifth over 240 ms. The
  row's end room allows for the wide place. NOT yet tested.
- Home fast scrolling (`RowPrefetch.kt` RowsAhead): rows are built two ahead in the direction of travel (was one), each with its
  first 7 tiles; quick separate presses are dropped once the page is 1.5 rows behind (held keys: half a row, as before), so the
  remote can't run onto rows not built yet. Library grid unchanged (already builds 2 rows ahead).
- Tested on the stick as 0.3.204-local: 16:9 wide library tiles with story (pictures now asked at 640 wide, Home's size, so they
  share its downloads; at 720 one took ~3 s), numbered row growing wide (its wide pictures now prefetched like other rows'),
  nav dot leaving towards Search and no sweep on return, 12 quick Down taps on Home ending with the highlight on a tile.
  Not tested: the nav dot from Settings (same code path as Search).

### Next CI build (tested as 0.3.199-local): preview pictures, "Still watching?", night mode, critics' score
- Preview pictures while scrubbing (`ui/player/PlayerExtras.kt` PreviewFrames, `Repo.trickplay`/`trickplaySheetUrl`): Jellyfin's
  trickplay sheets, fetched with `mediaHeaders()`, kept as compressed bytes (last 3 sheets) and one frame cut out with
  BitmapRegionDecoder. Shown 208 dp wide above the time label while the marker is being moved; the sheet around the current place
  is fetched as soon as the timeline is selected. Nothing shows when the server has none (`item.trickplay` empty), which is the
  case on the owner's server today: it needs "Enable trickplay image extraction" in the library's settings in Jellyfin and the
  "Generate Trickplay Images" scheduled task. Not yet seen working for that reason.
- "Are you still watching?": `AppState.unattendedEpisodes` counts episodes that started by themselves; any key in the player and
  any `go(Route.Player)` sets it to 0. When the third such episode ends, the player stops there and asks (Keep watching / Stop).
  Settings → Playback switch `askStillWatching` (default on). Not tested end to end (it needs three episodes played through).
- Night mode (`playback/AudioSink.kt` GainProcessor, `AudioMode.night`, `store.nightMode`): done in Bloom's own sound step, not
  Android's DynamicsProcessing; that attached, but 5.1 goes out through a DIRECT output thread that skips Android's effects. A
  compressor (above about -24 dB, 3:1, 10 ms / 350 ms) plus a 5 dB lift and the existing soft limiter; with 6+ channels the centre
  (dialogue) is raised to 1.5x and the LFE lowered to 0.6x. Forces decoding on the stick when "Send surround sound to the TV" is
  on. Switch in the player's Settings panel and in Settings → Playback. Checked for underruns on the stick; not judged by ear.
- Critics' score (`criticRating`, Rotten Tomatoes via the server's metadata) after the ★ score in the title page's Details;
  the Rating line now shows when any of the three exist.

### Next CI build (tested as 0.3.198-local): numbered row, libraries open shuffled, wide titles in libraries (item e)
- Numbered row (`home/Chips.kt` NumberedTile, `HomeRowView`): its posters now line up with the heading like every row's; the
  row starts `NumberAreaWidth` (22 dp, the same as `ContentStart`) further left, so the numbers sit in the page margin. It used
  to stop sliding once its last five places showed (rows stop when their last screenful is in view; with ten large places that
  is half the row), so half the presses only moved the ring; it now slides until its last three show.
- Libraries open in Random order (`LibraryFilters(sort = Random)`; the Watchlist still opens on Recently added). A chosen order
  is still kept for the session (`app.libraryFilters`, in memory).
- Library poster grids show some titles wide, two places across (`layoutGrid`/`GridLayout`, `FeatureTile`): unwatched,
  rated 7.5+, with a backdrop; at most one per row, and at least two plain rows between rows that have one. The backdrop is
  used rather than the thumbnail because the tile is cut to the posters' height, which clipped names printed on thumbnails.
  The grid is now laid out from `GridLayout` (row starts, place in row) instead of `row * columns + column`; Up goes to the
  title above the tile's first place. Not in the Watchlist, "View all" pages or the wide-tile view.

### Next CI build (tested as 0.3.197-local): remote behaviour sweep (item d, bug fixes)
- Library/Watchlist (`browse/LibraryScreen.kt` BrowsePage): coming back from a title, "All" lit up for ~0.2 s before the
  remote jumped to the tile. Cause (traced): when the title page's focused button is removed, Android clears focus and
  re-enters the window, and Compose hands focus to the first focusable, the toolbar. The toolbar is now a focus group whose
  `enter` is cancelled while the page is still placing the remote (`settling`, ends when the grid has focus or after 1.5 s).
  Back from the bar returns to the toolbar if that's where you left from (`lastOnToolbar`), otherwise to the tile.
- Settings: Back with a list open closes the list (onto its heading); Back from the options goes to their tab in the menu;
  Back from the menu opens the bar.
- Title page: Back in the lower half goes up to Play first, then leaves (handler always on while the page is current and reads
  `lower` only when pressed, so the slide still rebuilds nothing). Leaving an episode's player lands on that episode in the
  Episodes tab, in its season (`AppState.back` arms `DetailsMemory` with `ep:<id>` and the season; episode tiles are
  `restorable`). Not tested on the stick (needs an episode played).
- Player panel (`components/Panel.kt` SidePanel): Left closed the panel from a parent preview handler, before ◀ ▶ rows
  (subtitle size/timing) could use it; now it listens after the rows. Back with a list open closes just the list.
  Stepper not tested on the stick (the test film has no subtitles).
- Search: Right off the keyboard's right edge, from any row, goes to the first result; Left from the results returns to the
  key you were last on (`focusRestorer`). Up from the keyboard goes to the suggestion chips, then the bar.
- Checked and already right: entering a title page from Home, library, search, person and another title lands on Play; Back
  returns to the tile it was opened from in each case; Home: Back from a row opens the bar and Back again returns.

### Next CI build (tested as 0.3.196-local): nav pill, player errors and options (item c, general performance)
- Nav pill (`ui/SideRail.kt` TopBar): the "odd jump" after Back was the cursor snapping to the current page's name at full
  brightness the moment focus left the bar (and the white label hiding in it for a frame). Now nothing snaps on leaving: the
  cursor slides home while it dims. Moving to Search/Profile, the cursor no longer runs off the pill's edge and gets clipped:
  one white shape leaves the pill and becomes the circle (it targets the circle's measured bounds; fades on the way to the
  profile picture). Names are coloured by how much of the bright cursor is over them, so never white on white mid-slide.
- Code B20 ("couldn't be played on this device") was also shown for **server** errors: a 5xx from the stream (server busy,
  restarting, converter crashed) went through the "convert it" path, failed again and blamed the device. The owner's case
  matched a log of server timeouts/503s that day. Now: 5xx is retried from the same spot like a dropped connection, then
  shown as **B22** (server problem); B20 only when the device really can't decode even the converted stream. Every final
  player error goes to Recent errors; **OK on the error retries** from the same spot.
- Settings → Playback, "While watching": **Skip intros automatically** (the setting existed in `Store` but was never used;
  once per episode, so going back into the intro stays put) and **Match the TV to each video's frame rate** (off by default;
  `DisplayRate` in PlayerScreen sets `preferredDisplayModeId` at the same resolution before the video starts, resets on
  leaving). Fire OS only lists 23.976/24/25 Hz to apps while its own *Match Original Frame Rate* setting is on; without it
  only 25 fps video switches (to 50 Hz). The toggle's note says so when the film rates aren't offered.
- Performance sweep: Home Left/Right ~25 ms first frame, Up/Down ~34 ms; Watchlist grid 30–45 ms with ~5 ms of Bloom's
  own work per press (the rest is the GPU drawing a screen of posters). Bloom already draws at 1920×1080 (the stick
  scales to 4K) and is fully pre-compiled (`speed`); pictures are requested at display size. Nothing foundational left
  that would pay off clearly; the remaining cost is GPU fill on the PowerVR.

### Next CI build (tested as 0.3.192-local): Settings menu and genre rows (item a, continued)
- Measured: Episodes tab ~24 ms/press, no slow frames (season switch busy ~1 s while episodes arrive; left). Settings: each
  step down the left menu 45-120 ms (every pane passed was built, ~100 ms each); now the pane follows 140 ms after the remote
  rests (`shown` vs `tab`; Right builds it at once): 20-40 ms. A pane still takes 100-170 ms to build after the pause.
- Genre rows (`GenreRows`): Down/Up 40-55 ms, same cause as the grid; same build-ahead fix applied. Re-measured (0.3.192):
  16-18 ms (the first Down after switching view is still ~44 ms: nothing built ahead yet).
- Player controls: presses ~21 ms. While the controls are up over a playing video the GPU takes 30-38 ms a frame (video is a
  SurfaceView, unaffected; the controls animate at ~30 fps). Left as is.
- Settings (0.3.193): options scrolled up showed faintly beside the top bar; the solid page-colour strip over the pane's top
  now runs to 44 dp (below the bar's pill) before its fade (`Pane`).

### Next CI build (tested as 0.3.191-local): snappier title pages and library grids (owner's list item a)
- Measured press-to-screen on the stick (atrace: app `deliverInputEvent` to the next `queueBuffer`, plus frames over 16.7 ms
  in the 450 ms after each press). Before: title page ("More like this") every frame 60-100 ms (GPU ~60 ms: the backdrop was
  six full-screen paints - two backgrounds, picture, two shades, wash), so a tile's grow-and-ring played at ~10 fps; library
  grid Down 70-90 ms (a new row of 8 tiles built in the press's frame: ~50 ms compose + measure). Search keyboard, search
  results, person page and Home were already fine (20-30 ms, no slow frames).
- Fixes: `components/Blur.kt` `Shading` draws page-colour shading into a picture as it loads (banner shades, wash, fade); the
  title page's sharp backdrop is the home banner's request (`heroRequest`, shaded, shared memory cache) and its soft one is
  blurred + shaded + washed, faded in over the sharp one with `ModulateAlpha`; the person page's backdrop likewise; the home
  banner's `BannerShade` uses it too. Library grid (`LibraryScreen`): rows two beyond the needed window are built (and far
  rows dropped) 260 ms after the remote goes still, so presses find their row ready; a held key still builds on the spot.
- After: title page tiles 0 slow frames (worst 8 ms), the slide between its halves 0; library Down ~20 ms. Left/Right on
  the library ~35-45 ms to first frame, all of it the graphics side waking up (nothing redraws while idle); not Bloom's.

### Next CI build (tested as 0.3.190-local): player, a quick second Back leaves
- With the controls showing, Back hides them; a second Back within 450 ms was ignored (`hiddenAt`, written for "the same press
  arriving twice", which the remote doesn't do), so a quick double Back didn't leave the video. Removed. Tested on the stick:
  quick double Back leaves; a single Back still only hides the controls.
- Audit of the remaining remote rules (owner asked to clean up odd ones): kept held-key pacing (Details 90 ms, Library 75 ms,
  Search delete 60 ms, player skip 140 ms), long-press OK menus, double-open guards, two-press sign out / switch server, OK to
  start typing, Left on Play doing nothing. Leftovers from the old left side bar remain (Back on Home goes to the top bar and
  the tile stays wide without its ring; comments still say "side bar"); worth tidying when Home is next touched.

### Next CI build (tested as 0.3.189-local): one way of moving along a row
- Removed the old Left/Right handling on Home rows (it ignored a press whenever the row was more than ~1.2 slots behind going
  left, ~3.5 going right) and the Settings → Home switch "Quicker row movement" (`Store.quickNav`) that chose between it and
  `quickMove`. `quickMove`, which was already the default, is now the only path: taps are remembered (up to five ahead) and
  taken as the tiles arrive; a held key is paced by the row. Its two slide speeds (160 ms for presses under 260 ms apart,
  180 ms otherwise) are now one, 160 ms. Tested on the stick: 4 fast Rights, 4 fast Lefts, then single presses all land exactly.
- Owner's direction: clean up the "weird little rules and interactions" across the app (list item d/a); more to come.

### Next CI build (tested as 0.3.188-local): blank wide picture on a poster tile
- The owner saw a poster tile open wide with no picture (plain tint) for 2 s+, with nothing in the log. Pictures were fetched
  4 at a time (`fetcherCoroutineContext`), and OkHttp's own limit is 5 per server, while Home asks for dozens at once, so the
  tile the remote had just reached could queue behind posters further along. Now 10 and 10 (`BlushApplication`); decoding
  stays at 2. Measured: no change in frame times on the stick.
- Any picture that takes over a second (not from memory) now logs `Slow picture (Kind): N ms, of which M ms waiting its turn;
  came from network|disk` (`Perf.imageEvents`), so the next blank tile can be told apart: queue vs a slow server.

### Next CI build (tested as 0.3.187-local): Home sluggish for the first minute after starting
- Traced a fresh start (atrace from `am start` through the profile pick and Home moves). Home's first appearance ran ~20
  frames at ~28 ms in a row, the main thread waiting on the graphics chip each time; another frame stalled 320 ms allocating
  graphics memory. Both came from see-through layers drawn offscreen first: the banner (picture + two full-screen shades,
  flattened every frame, and again whenever the banner changes) and each first-screen row's fade-in.
- Fixes: the banner's shades are now drawn into the picture once as it loads (`BannerShade`, a Coil transformation in
  `home/Hero.kt`; the request carries the page colour), so the banner is one full-screen paint; the row fade-ins and the
  preview clip fade with `CompositingStrategy.ModulateAlpha` (each draw faded, no offscreen copy).
- Result over the first ~25 s from a fresh start: frames over 25 ms 31–35 → 8. First Home moves after starting: worst
  frame 36 → 22 ms, missed deadlines 10 → 8; now about the same as once warmed up (24 ms, 7).

### Next CI build (tested as 0.3.186-local): Home tile lag, first round (owner's list item b)
- Measured on the stick with `dumpsys gfxinfo … framestats` and `atrace` (Bloom is now `<profileable android:shell="true"/>`,
  so Compose's own trace sections and `android.os.Trace` show up; see CLAUDE.md). Steady taps along a row were fine; the
  stutter was the first press after resting on a tile (preview playing), and the poster rows' open-out.
- Cause 1: leaving a previewing tile removed its video view, and ExoPlayer blocks the main thread until the decoder lets go of
  the surface (52 ms asleep on the main thread in one 76 ms frame). Fixes in `home/Preview.kt`: leaving a tile only pauses
  (the decoder is stopped later, once the remote is still: `settle`); one `SurfaceTexture` is kept for Home's lifetime
  (`lendSurface`), so the player's surface never changes; and the clip now lives in one `PreviewOverlay` over the whole of
  Home (moved to the tile via `PreviewSlot`'s `onPlaced` coordinates, inset by the 2 dp ring so the ring stays on top)
  instead of an `AndroidView` added to each tile ~0.7 s after resting (a 15–20 ms frame) and removed on the next press.
- Cause 2 (partly): the window's theme background was painted under Bloom's own on every frame; dropped after the first
  frame (`MainActivity`). Home's background is now 2 coats instead of 3 (posters 4 instead of 5+).
- Result, worst frame on the first press after resting: poster rows 41–51 ms → 28–45 ms; Continue watching 40–67 ms → 30–62.
  Still left: each press on a poster row costs ~8–12 ms composing + ~7–10 ms layout (poster ↔ wide thumbnail swap), and the
  GPU (PowerVR GE8300) needs ~11 ms a frame, so frames during a row's slide often miss 16.7 ms. Not yet done: tile tint
  under loaded posters (one more coat), the row's "press ignored while the row catches up" pacing (feels like dropped presses).

### Next CI build (tested as 0.3.185-local on the stick): focus workarounds replaced (plan step 2)
- `components/Focus.kt`: `awaitFocus(where) { … }` / `FocusRequester.focusWhenReady(where)` / `tryFocus()`. Tries once per drawn
  frame (up to 60, ~1 s) instead of the old guessed waits ("delay 30–80 ms, try, repeat"). About 30 sites converted (Home
  Surprise-me options, Details play/restore, Person, Search, Libraries, Library menus/start/genre tiles, Settings, sign-in,
  pop-ups, player prompts and panels). Needing >6 frames → DEBUG line in logcat; never taking → Recent errors "Focus.<where>".
- `WithRail` safety net: no more 300 ms polling loop. A `snapshotFlow` reacts to the loss and restores after 150 ms (retrying
  5× 300 ms), recording "Focus.lost" with the screen name. Only when `app.current` is still the route the WithRail was created
  for: the first version also fired on the old screen during the 240 ms cross-fade into a title page and pulled the remote
  back underneath it (caught by the new log on the owner's stick: 4× "lost on Route$Details"; fixed before commit).
- Left as they were: Player's `focusWhenShown` (already frame-based) and timing waits that aren't focus retries (exit animations).

### Earlier, same CI build (tested as 0.3.182/0.3.183-local on the stick): errors and crashes also go to Android's log
- `ErrorLog.echo` (shared hook) → `CrashLog.log` on the TV: every new Recent-errors entry and every crash is written to logcat
  with tag `Bloom` (split under Android's ~4,000-character limit). At start-up Bloom logs "Bloom <version> started", the saved
  crash if any, and the newest 30 saved errors (one trace line each; more than that got pruned by the stick's 256 KB log).
- `scripts/logs.sh` reads it over adb (`-f`, `--restart`, `--all`); see CLAUDE.md. No visible change in the app.
- Recent errors now fold repeats of a connection failure: `ErrorLog.tidy` drops the device's own address and changing local
  port ("from /x.x.x.x (port 43066)") from the text, and lists saved earlier are tidied and folded when loaded. On the owner's
  stick 116 entries became 17 (one row ×92). Tested as 0.3.183-local.

### Build 261 → app 0.3.178 (pictures that fail to load are recorded)
- Owner reported (24 Nov, on 0.3.176): some posters, thumbnails, and details-page backgrounds/logos not loading. Nothing in
  the image pipeline changed in 257/259 (Coil set-up, `RemoteImage`, URL building untouched), so the cause isn't known yet.
- `Perf.imageEvents.onError` now records each failed picture in `ErrorLog` as "Image (Primary|Backdrop|Logo|Thumb|other)"
  with the reason (HTTP code, timeout, decode error). Next: read the owner's Recent errors list.

### Build 259 → app 0.3.176 (Home: the row no longer re-lays itself out on every press — AUDIT P3)
- `HoverPosterTile` used to change its real width (poster ↔ wide thumbnail), so each Left/Right re-measured the whole
  `LazyRow`, and `alignTo` had to re-anchor the list when moving left. Now each tile always reports a poster-sized slot
  (a `layout` modifier on the tile's root measures its content at the shown width but reports `slotPx`), and the tiles after
  the open one (and View all) are drawn shifted right by the extra width in `graphicsLayer`. The row-level `RowOpen`
  (key, index, width) is read only in layout/draw. Looks the same as before; the reveal from above still animates the width.
- `alignTo` lost its re-anchoring branch: every slot is the same width, so the distance is just index × (tile + gap).
- Untested on the stick. If anything looks wrong: neighbours overlapping the open tile, the ring in the wrong place, or
  Left/Right skipping a tile with Settings → Home → quicker movement off (focus search uses the shifted positions).

### Build 257 → app 0.3.174 (errors are recorded instead of thrown away; Mac app paused)
- **Plan agreed with the owner (24 Nov 2026):** Fire TV first. Step 1 = stop hiding errors (this build). Step 2 = replace the
  focus workarounds (the 300 ms watchdog in `SideRail.WithRail`, the "wait a frame and retry requestFocus" loops) one per build,
  using the new log to see how often each fired. Later: rebuild the Home wide tile as an overlay (AUDIT P3) and keep one
  long-lived preview player, which is how Netflix/Disney+ manage expanding tiles on the same hardware.
- New `shared/.../data/ErrorLog.kt`: keeps the newest 200 failures (repeats folded with a count), saved to
  `files/recent_errors.txt`. `logged("Where") { … }` behaves exactly like `runCatching` (same `Result`, still catches
  cancellation, so no behaviour change) but records the failure. Plain cancellations are not recorded; timeouts are.
- 109 `runCatching` blocks around server calls, loading, playback reporting and saved settings now use `logged` (Repo, Store,
  HomeCache, Playback, Home, Hero, Preview, Details, Person, Library, Libraries, Search, Settings, Auth, Player, SideRail).
  Left as `runCatching` on purpose: `requestFocus` calls (expected to fail while retrying; they're step 2), CrashLog, Perf,
  Locale lookups, sound effects, releasing players/effects.
- Settings → About → Diagnostics → **Recent errors**: the list (where, when, how many times, the message, Bloom file:line),
  with "Clear the list". `proguard-rules.pro` now keeps file names and line numbers so the lines are real.
- Build 256 failed: an `inline` function from `shared` can't be used by `app` when shared's Android half is compiled for Java 21
  and the app for 11. `shared/build.gradle.kts` now sets the Android compile to JVM 11.
- CI: the Mac app is no longer built on push; run the workflow by hand with "Build the Mac app" ticked to build it. `desktop/`
  is untouched.

### Build 254 → Mac 0.3.171 (Mac: nav bar redesign, Back button, title page background, Search page; TV unchanged)
- Owner's notes on 0.3.170, with a reference screenshot of another Jellyfin client's bar (flat dark pill, solid white
  pill on the current page, logo left, search + avatar right). Owner asked me to choose the pill's behaviour for a Mac.
- `NavBar.kt` rewritten: logo at left (below/clear of the traffic lights; bar is 80 dp, contents 12 dp lower), a round Back
  button beside it when `session.canGoBack` (replaces the "‹ Back" / "‹ Libraries" links on pages), a flat pill
  (#292A2F at 90%, 1 dp white-7% edge, shadow) whose current page is a solid white pill with dark text — slides (spring)
  between pages, and appears in place (no slide from x=0) when coming from Search / a title page (the "weird behaviour").
  Hover = faint white 8% under the name, immediately; no pointer-following highlight (lags with a mouse). Search circle +
  profile at the right. `BarHeight` = 80 dp is the top padding of pages under the bar.
- Title page: the backdrop is now fixed behind the page and the content scrolls over it; a blurred copy fades in (and the
  page darkens) as you scroll (0 → 1 over 70% of the banner height), so no seam. More like this = `PosterColumns`
  (6 columns sized to the window, first 12 → two rows); collections also 6 across.
- Search: big rounded box (magnifier inside, no accent outline, lighter on hover/focus, Clear button), 7-column results,
  and with nothing typed: recent-search pills + "Something to watch" (21 random films/series, once per sign-in).

### Build 252 → Mac 0.3.169 (Mac: TV-style pill navigation bar, Watchlist page, softer title-page edge; TV unchanged)
- Owner: the title page's hard line between the sharp picture and the blurred lower part looked strange; asked for the
  TV's pill navigation bar next.
- `NavBar.kt`: Search circle (left, after the traffic lights), centred pill with Home / pinned libraries (Store.railPins
  for this server + profile; the Mac has none until pinning exists there) / Libraries / Watchlist, profile circle (right,
  opens the menu). The highlight rests dimmed (22%) on the current page and, while the pointer is in the pill, slides
  (spring) to the hovered name and turns white with dark text; the pill grows 0.96 → 1 under the pointer. Dark #1E1F25
  pill and circles with the TV's top highlight and shadow. Wordmark and old tabs removed. Pages under the bar start at 64 dp.
- `WatchlistRoute` (favourites, films + series, newest first, up to 300) reuses LibraryScreen (no back link).
- Title page: the sharp backdrop is masked (Offscreen + DstIn gradient from 45%) so it melts into the blurred copy, which
  is darker at the left and bottom. Screenshot `desktop-nav.png` shows the pill with the pointer on Libraries.

### Build 251 → Mac 0.3.168 (Mac: title pages, Search; fixed performance timing; TV unchanged)
- Owner's overlay on 0.3.167 Home showed ~250–300 ms click/pointer→drawn with 0.3 ms drawing: mostly a measuring fault
  (tiles draw in their own layers, so the root only redrew on the next unrelated change) and probably the first, AOT
  "recording" launch. `Perf.tick` now forces a root redraw on each click / pointer change while the panel is shown.
  Asked for a re-measure on a second launch.
- `Details.kt`: the TV details page on the Mac — banner (backdrop, gradients, logo/name or SERIES kicker + episode name,
  year • length/seasons • 3 genres • score + age badge, 4-line overview), Play/Resume (series: next episode's code) →
  toast until playback exists, watchlist +/✓, watched eye (setPlayed returns the new state, compared to the request),
  restart when part-watched; tabs Episodes (season pills, episode rows with still/progress/UP NEXT) / In this collection /
  More like this / Extras / Details (overview, facts, director/writers/cast) over a blurred, darkened backdrop.
  Opened from Home tiles, banner More info, library posters, More like this.
- `Search.kt`: search as you type (280 ms pause) with `repo.searchTitles`, poster grid, recent-search pills (Store's list,
  shared with the TV's). Search button at the top right, ⌘F. TV's people / studios / did-you-mean sections not yet.
- Screenshots added: desktop-details.png, desktop-search.png.

### Build 250 → Mac 0.3.167 (Mac: Java 25 + warm-start cache, snappier scrolling, self-update; TV unchanged)
- Owner on Mac Home: some lag while tiles load; scrolling (especially sideways) not very responsive; tired of Privacy &
  Security → Open Anyway after every reinstall.
- Bundled runtime is now Temurin **25** (cache key temurin-25…). Launcher: first launch of each version runs with
  `-XX:AOTCacheOutput=~/Library/Caches/app.blush.mac/bloom-<ver>.aot` (JEP 514/515: classes + method profiles, written when
  Bloom quits); later launches use `-XX:AOTCache=` it, so Java starts warm. Old .aot/.jsa files are deleted. The training
  run's quit takes a few seconds longer (it builds the cache).
- Scrolling: `-Dskiko.rendering.macos.waitForPreviousFrameVsyncOnRedrawImmediately=false` (reported fix for laggy
  scrolling/resizing on macOS) and `-Dcompose.scrolling.smooth.enabled=false` (no animated smoothing on top of the
  trackpad's own; mouse wheels step like native Mac apps). Not verified on a Mac yet.
- `Updater.kt`: Help → Check for Updates… reads "Mac app: x.y.z" from the latest release's notes (GitHub REST API), downloads
  Bloom-mac.zip with Java's HttpClient (no quarantine flag, so no Gatekeeper prompt), unpacks with `ditto` next to the
  running app, and a detached script swaps Bloom.app once this copy has quit, then opens it. The launcher passes
  `-Dbloom.app` (the bundle path). A launch-time check (after 4 s) shows a toast when a newer version exists.
- One-time: this version must still be installed by hand (or with the Terminal command given to the owner).

### Build 248 → app 0.3.165 (phase 3 starts: Mac Home in the TV's layout; TV unchanged apart from two moved files)
- Owner wants the Mac to look close to the TV app. Phase 3 brings the TV's screens over one at a time, Home first.
- Shared: `ui/components/Icons.kt` (pure Compose vectors) and `ui/CategorySpec.kt` moved to shared commonMain (same packages).
- Mac `Home.kt`: `HomeState` (featured + rows, loaded top-down, 6 at a time, 15 s give-up) with the TV's row recipe copied
  from `HomeModel.load()` (same titles, order, daily dice, Settings hidden rows / custom order / row size / genre count),
  minus Starring / Directed by (need the credits index), the numbered list and chips. TODO: share one recipe with the TV.
  Banner as on the TV (backdrop crossfade, the two gradients, logo or name, details line, 2-line description, Play pill /
  More info / watchlist +/✓ which works, dots that fill over 9 s and are clickable; pauses while the pointer is over it).
  Rows: posters 150 dp, Continue watching 16:9 cards 252 dp with progress, hover ring + grow, ‹ › arrows while the pointer
  is over a row (trackpad swipe / Shift+wheel also scroll). Top bar: Home and Libraries tabs over a soft shade; Home runs
  under the bar. Go menu: Home ⇧⌘H.
- Title pages and playback aren't on the Mac yet: Play / More info / tiles show a short message (`Session.toast`).
- Screenshot `desktop-home.png` (invented titles).

### Build 247 → app 0.3.164 (CI builds only what changed; Mac: ⌘W, library names; TV unchanged)
- Owner: Mac sign-in and libraries work on the real server; window drags fine by the top edge. Asked whether every change
  rebuilds the APK.
- CI now has a "Which apps changed" step (diff of the push): `app/` → TV only, `desktop/` → Mac only, `shared/`, Gradle
  files or `.github/` → both; manual runs build both. TV steps run under `env.BUILD_TV`, Mac under `env.BUILD_MAC`.
  Release notes are one line per app (`.github/release-notes.sh`), so a Mac-only build doesn't claim a new APK. The shots
  branch is rebuilt from its previous content plus the new pictures. The 2-day `bloom-apks` artifact upload was dropped
  (the release has the APK). A skipped app keeps its last release file; versionCode still = run + 236 (gaps are fine).
- Mac: Window menu with Close Window (⌘W, quits — single-window app) and Minimise (⌘M). Library tiles: Jellyfin's
  library pictures have the name painted on, so the name is now written under the tile (beside the count), and on the tile
  only when there's no picture.

### Builds 244–246 → app 0.3.161–0.3.163 (Mac port phase 2: sign in and browse libraries on the Mac; TV unchanged)
- Shared data layer: `Repo`, `Store`, `HomeCache`, `FilteredPager` and `ui/Format.kt` moved to `shared/src/jvmShared/kotlin`
  (same packages), a folder compiled into both the Android and desktop targets because it needs the JDK and Jellyfin SDK.
  `Repo(jellyfin, baseDevice, cacheDir, store)`: each app builds its own SDK instance (Android needs a Context) — see
  `BlushApplication.onCreate`. `Store(prefs: Prefs)`: `Prefs` mirrors the SharedPreferences calls Store uses; TV wraps
  SharedPreferences (`data/AndroidPrefs.kt`), Mac uses `DesktopPrefs` (JSON in ~/Library/Application Support/Bloom,
  owner-only file). Playback's device profile now takes `BlushApplication.context` (Repo has no context any more).
- Mac screens (`desktop/`): `Session.kt` (screens + history, Back = Esc / ⌘[ / mouse back button / "‹" links),
  `SignIn.kt` (server address + servers found on the network → "Who's watching?" → password; remembered sign-ins are
  checked, password-less profiles go straight in), `Browse.kt` (top bar with draggable strip, profile menu: switch profile /
  sign out / change server; Libraries as 16:9 tiles with title counts; a library as a poster grid, loaded 120 at a time,
  sorted by name), `Controls.kt` (PrimaryButton, QuietButton, TextLink, Field, Avatar, HoverTile, `mouseTarget`).
  Posters don't open anything yet (details page is phase 3). Menus: Go (Back ⌘[, Libraries ⇧⌘L), View (performance).
- Coil 3 on the Mac (disk cache in ~/Library/Caches/app.blush.mac/images), slf4j-nop for the SDK.
- Window dragging: the window is drawn under a see-through title bar, so `WindowDraggableArea` strips (28 dp along the
  top, and the 56 dp top bar) are where it can be dragged. Untested whether macOS also drags natively there.
- Screenshots now: desktop-server/profiles/password/libraries/library/menu.png, from invented names and titles. Checked by eye
  (build 246): hover rings, profile menu, accent outline while typing, grids. TV compiled; owner to confirm sign-in, settings
  and playback still behave after the data-layer move (same SharedPreferences file "blush", so nothing should be lost).

### Build 240 → app 0.3.157 (Mac: instant button states, View → Show performance; TV unchanged)
- Owner: the slowness is buttons reacting to the pointer/clicks. `HoverPill` now has no fades or press-dip animation (states
  snap, like Mac buttons). New `Perf.kt`: View → Show performance (⌥⌘P) overlay with click→drawn, pointer→drawn and draw time
  (last + worst), measured by `Modifier.perfMeasured()` on the window root. `Shots.kt` prints the CI hover-frame time.
- Owner on 0.3.158 (M-series Mac): resize white edge gone; "feels somewhat faster". Overlay after 18 s: click→drawn 3.5 ms
  (worst 170), pointer→drawn 28.9 ms (worst 114), drawing 0.5 ms (worst 1.2). So our UI code is cheap; the worst cases are
  Java warming up in the first seconds, and hover lands ~2 frames after the move (Compose handles moves on the next frame).
  Possible later: bundle Java 25 and its AOT cache (JEP 483/515) to cut warm-up. Kept the overlay for future screens.
- Reading the overlay: big click/pointer→drawn with small "Drawing" = delay
  before Bloom gets the event or after it draws (Java/Metal pipeline, JIT warm-up); big "Drawing" = our UI code.

### Build 239 → app 0.3.156 (Mac: no white edge while resizing, faster launches; TV unchanged)
- Owner tried Bloom.app on the Mac: opens, hover/click work, Dock icon shows. Reported: "feels a little slow" and a trailing
  white border while resizing.
- White border: the AWT window's own background was white and macOS fills new space with it before Skia draws; `Main.kt` now
  sets window/contentPane/rootPane background to Graphite (synchronously in `remember`, before the first paint).
- Launch speed: the launcher uses `-XX:+AutoCreateSharedArchive` (class data archive in ~/Library/Caches/app.blush.mac, per
  version), so the second launch of each version starts faster. Hover fades 120 → 60 ms (Mac buttons react near-instantly).
- CI prints the native libraries inside bloom.jar after `appJar` to confirm only macOS arm64 graphics code ships.
- "Slow" not yet pinned down (launch vs. hover vs. resizing); asked the owner.

### Build 237 (new repo's run 1) → app 0.3.154 (Mac port phase 1: shared module + Bloom.app; no visible change on the TV)
- Owner wants the Mac app **mouse/trackpad first** (not arrow keys); `docs/MAC_PORT.md` now has an "Input on the Mac" section.
- New `shared/` Kotlin Multiplatform module (Android via AGP 9's `com.android.kotlin.multiplatform.library`, plus `jvm("desktop")`),
  Compose Multiplatform 1.12.2 (built on Jetpack Compose 1.12.1, same as the app). `:app` depends on it.
  Moved (same package names, so no imports changed): `data/SurpriseOptions.kt`, `playback/Languages.kt` (Languages, LangPrefs,
  TrackPick), `ui/player/SubtitleLayer.kt` (SubLine, TimedCue, SubtitleStyle, `SubtitleOptions` lists, `Srt` parser, SubtitleLayer),
  `ui/theme/Colors.kt` (Accent(s), Backdrop(s), BlushColors, `Blush.colors`, BlushTheme). The app keeps the Android parts:
  `SubtitleText` (ExoPlayer cues, fetch; `parseSrt`/`at` delegate to `Srt`), `SubtitleLook` (lists delegate to `SubtitleOptions`;
  fonts, `of(store)`, picture subs), `Theme.kt` (Manrope from R.font, BlushType, Text).
- New `desktop/` module (Compose for Desktop): `Main.kt` (window, see-through Mac title bar), `WelcomeScreen.kt` (wordmark +
  subtitle preview with hover/click pills for edge and background — proves shared UI + mouse handling), `Pointer.kt` (`HoverPill`,
  `PointerProbe`), `DesktopTheme.kt` (Manrope as 5 static weights in resources/fonts, made with fonttools from the variable font,
  whose default is its lightest weight), `Shots.kt` (screenshot harness).
- CI: `:desktop:shots` renders `desktop-welcome/hover/clicked.png` at 2x with a simulated mouse into the `shots` branch; then
  `:desktop:appJar -PdesktopTarget=macos-arm64` + `desktop/mac/make-app.sh` (Temurin 21 JRE for macOS arm64, cached per month,
  shell launcher, `bloom.icns` drawn in `desktop/mac/bloom-mac-icon.svg`) → `Bloom-mac.zip` on the `latest` release.
  The Mac steps run after the APK is published, so a Mac failure can't hold back a TV build.
- Bloom.app is unsigned and untested on a real Mac: first launch = System Settings → Privacy & Security → Open Anyway.
- Repo recreated as **public** on 23 Nov 2026 (the old private one ran out of GitHub Free's Actions allowance), starting
  from one clean commit with personal details removed; this file is the record of the old history. Builds 237–238 compiled
  first time: APK 0.3.154 (versionCode 237) and `Bloom-mac.zip` (91 MB, Bloom.app 194 MB) on the release; desktop
  screenshots checked (fonts at the right weights, hover and clicks work). Bloom.app not yet opened on a real Mac.
- This repo is meant to be public: never write the owner's name, addresses, IPs, server details, library titles or viewing
  habits into it.

### Runs 232–234 → app 0.3.149–0.3.151 (subtitles: Bloom draws text subtitles itself; many more options; timing shift)
- New `ui/player/Subtitles.kt`: `SubtitleText` (ExoPlayer `Cue` → `SubLine` keeping italic/bold/underline and top placement; SRT parser; `fetch` of `/Videos/{id}/{msId}/Subtitles/{idx}/0/Stream.srt`), and `SubtitleLayer` (Compose renderer: font, weight, colour, edge Shadow/Outline/Thick outline/None, per-line rounded background None/Light/Dark/Solid, size, height; lifts 118 dp while controls show). Also used by the Settings preview, so it matches exactly. Platform-neutral apart from the Cue conversion — reusable for the Mac port.
- PlayerView's `SubtitleView` now only shows for picture subtitles (PGS/VobSub); text cues come via `onCues` into `playerLines`.
- Timing shift (player panel → "Subtitle timing", Left/Right ±0.1 s, OK resets; ±30 s): first non-zero shift fetches the whole track as SRT and reads it at position − shift (40 ms clock). Resets per title.
- Player panel also has "Subtitle size" (Left/Right), saved to Settings.
- Screenshot test `subtitles.png` (six looks). CI caches Robolectric's android-all jar (Maven Central returned 429).
- Mac port planned in `docs/MAC_PORT.md` (phase 1 done in build 237).
- `SubtitleLook` rewritten: sizes (6), fonts (Bloom/Classic/Serif/Condensed/Typewriter), weights, colours (6), edges, backgrounds, positions. Store keys `subEdge`, `subBg`, `subFont`, `subWeight`, `subPos`; old `subStyle` (Box) migrates to edge None + background Dark.

### Run 231 → app 0.3.148 (run 228 cancelled, 229 failed on `app` shadowing, 230 compiled but artifact upload hit the storage quota; all ship here)
- CI now also publishes the APK to the GitHub release `latest` (https://github.com/blustardave/bloom/releases/tag/latest), which doesn't count towards Actions storage; the artifact upload is continue-on-error. (library genre rows; Surprise me options)
- Library "By genre" rows: the selected tile's right edge was clipped at the screen edge (row scrolled only enough for the unscaled tile). LazyRow now inside `GentleScrolling` (8% margin each side).
- Surprise me: new round filter button to its right (Right/Left move between them) opens a pop-up: Pick from (Films/Series/Both), Genre (scrollable list from `repo.genres()`), Length (any / <1½h / <2h / >2h; films only, filtered client-side from 40 random), Rating (any/6+/7+/8+), Already watched (left out/included), Reset, Done. Saved in `Store.surpriseOptions` (`data/SurpriseOptions.kt`); the button's second line is `SurpriseOptions.describe()`. No silent fallback to watched titles any more: "Nothing matches, try other options".
- `rememberFirstFocus` (ConfirmDialog.kt) is now public.

### Run 228 → app 0.3.145 (Continue watching order: Bloom sets the watched date itself)
- Owner: titles watched in Bloom go to the END of Continue watching; titles watched in the official Jellyfin app go to the front.
- Checked the server source (SessionManager.OnPlaybackStart/Progress/Stopped set `LastPlayedDate = now`; `SaveUserData(UpdateUserItemDataDto)` only changes the date when one is sent). So Bloom-watched items with old/no date means Bloom's playstate reports are not landing, while the direct `updateItemUserData` resume-place save (no date) still worked → resume point present, date missing → sorted last.
- `reportStopped` now always (≥15 s watched) does one `updateItemUserData` with `lastPlayedDate = LocalDateTime.now()` (SDK serialises with the device zone offset) plus the place when under 90%. Report failures are logged: `adb logcat -s BloomReport`.
- Root cause of failing reports still unknown; if the log shows errors, fix them next.

### Run 227 → app 0.3.144 (Continue watching includes the next episode, ordered by watch history)
- Owner: shows vanished from Continue watching when an episode finished, and recent things ended up at the back. Cause (Bloom): the row was only the server's resume list (part-watched items), with no Next Up.
- `Repo.resume()` now merges three requests in parallel: resume items, Next Up (`enableResumable=false, enableRewatching=false`), and `history(0, 80)` (DATE_PLAYED desc). Walks the history newest first, one tile per series/film: series whose last-played episode was finished → its Next Up episode; part-watched → the resume item; finished film → dropped. Part-watched items older than the history window are appended. Max 20.
- Removing a not-yet-started next episode stores its id in `Store.hiddenNextUp` (no progress to clear); it returns naturally once a later episode is watched. Dialog text differs for that case.

### Runs 224–225 → app 0.3.141–0.3.142 (player prompts polish)
- Skip intro countdown default is now **Fill** (`PromptFace` style default), the owner's pick.
- Every prompt has a hairline edge (white 24% at rest, black 16% selected), a dark layer under the resting white, a soft shadow when selected, and shadowed white text/✕, so they show over white pictures. New screenshot `bright-frame.png`.
- ✕ shadow is a plain offset copy (no blur: Fire Stick ignores blur below Android 12). The dark rectangle behind the title in tiles-frame.png is a Robolectric artefact of the stand-in background, not app code.
- Dismiss (credits tiles) is a compact pill: ✕ and word 5 dp apart; offset left by `CloseInset` so the ✕ lines up with the first tile.

### Run 222 → app 0.3.139 (CI housekeeping only, no app change)
- GitHub warned Actions storage was 90% full (0.45 of 0.5 GB). Deleted ~178 old artifacts (569 MB → 5 MB). APK artifact retention 30 → 2 days; removed the `bloom-shots` artifact upload (screenshots still go to the `shots` branch).

Runs 202–206 → app 0.3.134–0.3.138 (built; prompts checked by eye in screenshots, not on a device).
- SCREENSHOTS: `app/src/test/java/app/blush/tv/PromptShots.kt` (Robolectric, native graphics, 960×540 dp, plain Application) renders the player prompts on a fake frame. CI runs it after the APK and force-pushes the PNGs to the `shots` branch (artifact downloads are blocked from the agent workspace). Fetch: `git fetch -f origin +shots:refs/remotes/origin/shots && git show origin/shots:buttons.png > x.png`. Add new screens to the test to check them by eye.
- `ui/player/Prompts.kt`: prompt faces (`PromptFace`, `PromptIconFace`, `CloseFace`) with no focus logic, wrapped by `PromptPill` / `PromptIconButton` / `SubtleClose` (FocusSurface). Countdown styles Edge / Bar / Fill drawn inside the clipped shape; default Bar (thin bar along the bottom).

Run 201 → app 0.3.132 (not tested on a device). Owner's B31 on an HEVC Main 10 1080p EAC3 5.1 MKV: direct play stalled, the forced conversion (reasons AudioCodecNotSupported, DirectPlayError — video should be copied) delivered nothing. Cause not found yet; asked for the server's FFmpeg log. B31 now also reports the first try (method, file bitrate, where it stuck, how much was buffered); "stuck 0 s" bug fixed.

Run 200 → app 0.3.130 (unconfirmed, not tested on a device).
- Prompt buttons back in the player's style: 32dp, 8dp corners, white 14% → white when selected, no outline. Countdown line drawn in the button's own modifier on its exact edge (BlendMode.Difference, so it shows on both states).
- Credits row: quiet ✕ (`SubtleClose`, no box until focused) on the left, Next episode, round skip button (`PromptIconButton`, solid `Icons.SkipAhead`, centred).
- Credits tiles: full width, 5 wide `TitleCard`s (thumb + logo, like Continue watching) with the focused title's name, year · runtime · genres and two lines of overview above; ✕ Dismiss quiet, above on the left; deeper gradient.

Run 199 → app 0.3.129 (unconfirmed, not tested on a device). NOTE: app version = 0.3.(run number − 83).
- Prompt buttons restyled after Netflix's Skip Intro: 4dp corners, dark see-through with a white outline, white when selected, text truly centred (no font padding). Countdown line now on the button's own edge (dark when selected).
- Skip intro pressed with the controls up also hides them.
- Credits: Next episode + square skip-icon button (`Icons.SkipAhead`) + small ✕ (`creditsDismissed`, watch the credits). Prompt content frozen while visible (`toEnd`), and `playNext` hides it at once — fixes other buttons flashing up when Next episode was pressed.
- Loading: spinner always centred; note under it with `describeSource` (method, codecs, container, server's TranscodeReasons). Stall only counts when the buffer isn't growing either.
- Error codes: B10 server refused to start, B11 no reply in 25 s, B20 device can't play (ExoPlayer code), B21 connection lost, B31 conversion too slow; each with the stream description. Error text centred.

Run 198 (unconfirmed, not tested on a device): the next episode keeps the exact audio / subtitle track.
- Before: only the track's language was remembered per series, so a second track in the same language (anime "Signs & Songs" vs "Full", commentary) or an untagged track went back to the default.
- `TrackPick` (Languages.kt): language, name, forced, codec, position within its language; saved per series (`Store.serAP_`/`serSP_`, "off" for subtitles off) when a track is chosen; `TrackPick.best` scores the next episode's tracks (same language required, then name 8, forced 4, codec 2, position 1). Used first in `preparePlayback`'s first-time choice; falls back to the old language rules.

Run 197 (unconfirmed, not tested on a device): audit P4, B2, B6.
- More like this: `Repo.tagTable(type)` builds tag→count once per kind by one paged pass (fields = TAGS, 1,000 a page), kept 6 h; `warmTags()` runs 4 s after Home loads. Replaces the per-tag count requests. Results cached 30 min (`similarAt`).
- Player: the Skip intro countdown only runs while playing.
- NEXT (see docs/AUDIT.md "Status"): owner to test Home with tiles-as-posters and previews off; if smooth, rebuild the wide Home tile as an overlay (P3). Then P8, banner clock (P6), image-subtitle burn-in (B7), splitting PlayerScreen/HomeScreen.

Run 196 (unconfirmed, not tested on a device): audit step 1 (docs/AUDIT.md P1, P2, P5, part of P6).
- Coil: decode limited to 2 at a time, fetch to 4 (`limitedParallelism`). Posters asked for at 280 px (was 360), quality 82 for pictures <= 400 px wide (posters re-download once).
- Tile pictures fade in with `fadeInOver` (tile colour painted over and thinned; no extra layer) in PosterCard, library and details tiles.
- Home: the "row scrolled out of sight" watcher keys on first/last visible index instead of building a set every frame. Banner clock left as is.

Run 195: no code change. Whole-app audit written to `docs/AUDIT.md` (performance findings P1–P9, bugs, UX, suggested order).

Run 194 (unconfirmed, not tested on a device): prompt tweaks.
- PromptPill: 30dp tall, 7dp corners, lighter; always 3dp padding (the countdown line no longer shifts it); one fixed spot (PromptEnd/PromptBottom = 44/124dp) with or without the controls. Intro prompt now 8 s.
- Credits: "Next episode" first and selected, "Skip credits" second (round button gone).
- Focus: `promptHadFocus` (onFocusChanged on prompt containers); when the prompt goes with the controls up, focus goes to Play / Pause (pressing Skip credits with the controls up left nothing selected).
- Tiles: effect keyed on `creditsTiles.isEmpty()` too, so reaching the credits before the titles arrive no longer loses them. Playback info gains "Intro & credits" rows (segment times, tile count) for checking Bookend timings.

Run 193 (unconfirmed, not tested on a device): intro / credits rebuilt around Bookend segments.
- Segments: only the server's media segments (Bookend sends one INTRO + one OUTRO, episodes and films), fetched each playback. Chapter fallback and the "Skip intros automatically" setting removed; 40-second credits fallback removed.
- Intro: `PromptPill` "Skip intro" bottom right, selected, with a white outline that runs out over 5 s (`introTimer`), then slow fade; with the controls up it shows above them and Up from the seek bar reaches it. Pressing skips to INTRO end with a quick fade.
- Credits (`inCredits` = OUTRO start..end only): episode with a next episode → "Skip credits" (to OUTRO end) + round Next button, or just "Next episode" when the OUTRO runs to the end (within 1 s). Film / last episode of a show (seasons flow on) → 5 s in, up to 5 More like this tiles (series' for an episode) slide up with a small Dismiss above; first tile selected; Back dismisses; a tile replaces the player with that title's page over the watched title's page.
- Watched: leaving at or after the OUTRO start also calls `setPlayed(true)` after the stop report.

Run 192 (unconfirmed, not tested on a device): tag-weighted More like this, chapter fallback for skip intro.
- `Repo.computeMoreLikeThis`: counts how many films/series carry each of the title's tags (limit=0 queries, cached in `tagCountCache`), weights shared tags by rarity (ln(N/n)/ln(N), 4 pts each, capped 14), and adds a candidate query by the 10 most distinctive tags (on <= 1/5 of the library).
- Skip intro already existed (server media segments, needs a segment plugin such as Intro Skipper on Jellyfin 10.10+). New `Repo.segments(item)`: with no server segments, an episode's chapters named Intro/Opening/Recap/Credits/Ending become segments (intro/recap only if short and in the first third; credits only in the last third).

Run 191 (unconfirmed, not tested on a device): themes + settings + details/back tweaks.
- Themes: `Backdrop`/`Backdrops` in Theme.kt (Graphite #161618 default from the owner's reference, Midnight = old #0C0D12, Black, Navy, Plum, Espresso, Forest); `Store.backdropId`, `AppState.setBackdrop`, swatches in Settings → Appearance → Theme. Window background colour now #161618.
- Settings: tab blurbs removed under each right-side title; title gap 16dp so the first option lines up with the profile card. Pane top fade now paints the page colour over the strip instead of an Offscreen DstIn layer (suspected of softening text).
- Details: tab labels don't switch tab while a Back-restore is pending; `restorable` retries focus up to ~1 s (Back from an actor landed on More like this).
- Nav bar: on reappearing it waits for the screen change (260 ms + 2 frames) before sliding in, and slides 24dp not 60dp.

Run 190 (unconfirmed, not tested on a device): nav pill reset, Home first scroll, no trailer.
- Nav pill: `NavBar.entries` counter bumped by `enterRail`; NavBarHost then forces focus onto the current screen's control if it landed elsewhere (focus group restoring last child was the suspect) and snaps the cursor there; cursor also snaps the moment focus leaves.
- Home: outer `LazyListState` uses `LazyListPrefetchStrategy(nestedPrefetchItemCount = 7)` (default 2 built the rest of a row's tiles on the frame it appeared); pictures of the next rows are enqueued as `firstVisibleItemIndex` changes (the quiet warming waits while the remote is in use).
- Details: trailer button and trailer lookup removed (Extras tab stays).

Run 189 (unconfirmed, not tested on a device): maximum playback compatibility.
- `Playback.profile`: per-decoder profile list (H.264 baseline/main/high/high 10/high 4:2:2 as the hardware lists them; HEVC main/main 10) sent as a `VIDEO_PROFILE` EQUALS_ANY condition, so 4:2:2/4:4:4/12-bit files are converted up front instead of failing after a long wait; HEVC/AV1 capped at 10-bit. If h264 lists no main/high, no profile limit is sent. NOTE: `ProfileConditionType.EQUALS_ANY` was not compile-checked before push.
- Surround outputs: DTS/TrueHD (when not passed through) are mixed to at most 5.1 by the server (audio only). Dolby Vision P7 deliberately not blocked (plays as HDR10 base layer).
- Player: direct-play stall fallback shortened to 15 s (conversion keeps 25 s). Not done: image-subtitle burn-in avoidance.

Run 188 (unconfirmed, not tested on a device): Continue watching + looks.
- `Repo.resume()` sorts by lastPlayedDate desc (newest was at the end). `reportStopped` re-saves the position (>=15 s, <90%) with updateItemUserData because the server drops places under its minimum-resume share (5%), so short watches never reached Continue watching.
- Player top icons are white-10% circles that turn white (like RoundIconButton); play button 14% idle. Hold-down pop-up (`PopupPanel`) 230dp wide, see-through (0x99101116), no outline.

Run 187 (unconfirmed, not tested on a device): feedback round.
- Playback profile: HEVC always counts as 10-bit-capable when a hardware decoder exists (user's HEVC Main10 SDR film was being converted); stereo downmix by the server only for dts/dca/truehd/mlp (was every non-passthrough codec, i.e. AAC/AC3 5.1 films were converted too).
- Search: Up from the top tiles -> first suggestion/recent pill, else the nav bar; picking a pill -> remote on the first result tile once results arrive (`pickedFromPill`).
- Watched button on details is an eye (`Icons.Eye`, accent + tinted circle when watched).
- Player look: SidePanel floating = 18dp, hairline border, bolder title; `LocalRowCorner` default 12dp; ChipButton/OutlineButton pills (no caps); layout unchanged.
- Nav pill: drawn at the current screen's name whenever the remote is out of the bar; snapped there on every focus change (in and out).
- Settings -> About: "Show statistics on screen" toggle brings the overlay back (`Perf.overlay`, saved in `store.showStats`) to catch Home lag.

Run 186 (unconfirmed, not tested on a device): nav pill, preview logo, player watchdog.
- Nav pill: snaps to the current screen's name the moment the remote leaves the bar (no 350ms delay), so it dims on the right name and never jumps on return.
- Preview logo (`PreviewSlot`): sized from the tile (BoxWithConstraints) and pinned BottomStart. Cause of "middle-left / too small" NOT confirmed.
- Player: `preparePlayback` has a 25s timeout (message instead of an endless spinner); buffering for 30s -> converts once (transcode), then shows "taking too long".
  No player code had changed since the earlier builds, so a spinner that never ends is probably the server/stream; the real cause is unknown.

Run 186 (unconfirmed, not tested on a device): nav pill snaps to the current screen the moment the remote leaves the bar (no slide-then-fade on the scrolled-to name);
preview logo sized from its tile (BoxWithConstraints) and pinned bottom-left. Player: the "not starting" watchdog now watches the picture not advancing for 25 s (`stalledFor`), not the buffering flag (which could flap and never reach 30 s); a "Still starting…" line (method) shows under the spinner after 8 s. Root cause of the stuck files NOT found (needs the file's stats: Method / codec).

Run 185 (unconfirmed, not tested on a device): Surprise me, More like this.
- Surprise me: Right is swallowed (it jumped to the banner); Icons.Dice tumbles (720deg, pop, hop, 800ms) while the pick is fetched, page opens when both are done.
- `TopAwareGrid` Column now `wrapContentHeight(unbounded = true)` (like the library grid): rows past the bottom edge were squeezed to zero height, so 4+ rows of More like this broke when scrolling down.
- Home "can't keep up with the cursor": not diagnosed (no data).

Run 184 (unconfirmed, not tested on a device): watchlist button, pop-ups, library spacing.
- `Repo.setFavorite` returned the new favourite state, so REMOVING always looked like a failure and was reverted (why the banner heart "couldn't be unpressed");
  it now returns `isFavorite == requested`. Banner + details watchlist button is now Plus / Check (accent tint when listed), not a heart; a banner press resets the
  banner clock. Titles added from the banner lead the Home watchlist row (`HomeModel.listedItems`; the server can't sort by date favourited).
- Watchlist grid: `GridMemory.focusedPos`; if the remembered title is gone, the remote starts on the one before it.
- Library: "Favourites" -> "Watchlist"; toggle options padded 13dp; tile gaps 9dp / 12dp.
- Pop-ups: `PopupPanel` / `PopupRow` (ConfirmDialog.kt) share Settings' look; `TileMenu` and `ConfirmDialog` use them, and keep asking for focus until the first row takes it.
  Settings -> About -> Statistics opens `StatisticsPopup` (live `perfText()`, measures only while open); the on-screen overlay stays off (`Perf.overlay`).
- NOT done: preview logo position (needs the screenshot / which title), "Nav bar zoom problem" (no description given).

Run 183 (unconfirmed, not tested on a device): two fixes on 182.
- PaneScroll: the "go all the way up" rule no longer needs the target to be above the fade (`state.value > 0 && state.value + offset < titlePx`); before, a top option that was already visible never triggered it.
- Library dropdown close: the `canFocus = !closing` trick is REMOVED (it probably made the buttons unfocusable, so the SideRail watchdog handed the remote to the first tile after ~1s).
  Back to the 180 behaviour (request, remove menu, keep requesting up to ~640ms) plus `quiet` (no focus highlight on the other toolbar controls while `closing`) to hide the brief fall to "All"/"Genres".
  Root cause of the first requestFocus failing is still unknown.

Run 182 (unconfirmed, not tested on a device): feedback round on 181.
- Banner buttons: Play, Info, Heart (Right from the heart -> dots). Splash back to the disc (r 50, centre 62) after the outline mask looked worse.
- Settings: page title/blurb/headings/notes all start at 14dp = row text (cards' borders hang left of the text); accent swatches unboxed (`card(boxed=false)`);
  PaneScroll titlePx 260dp; style options without detail text; LibraryRow Down -> first icon (`focusProperties { down = firstIcon }`).
- Nav bar: pill cursor snaps to the current screen 350ms after the remote leaves (LaunchedEffect(nav.focused)).
- Library: dropdown close: page Column `canFocus = !closing` (buttons override true) so nothing else can catch the remote, retry loops before and after the menu is removed.
  Toolbar vertical alignment with the heading NOT changed (unclear request).

Run 181 (unconfirmed, not tested on a device): polish round.
- Home/details: description text 11sp/15sp (`BannerDescriptionStyle`, height 32dp); details lower description 12sp. Details button row gap 8dp like Home;
  `RoundIconButton` default bg 0.10. Banner text now fades in 110ms when focus leaves and also fades with the scroll (160px).
- Settings: Nav Bar tab caches libraries (`cachedLibraries`) and refreshes quietly; pinned + others are ONE keyed loop (pin toggle no longer drops focus
  to the tabs); nav bar Style dropdown moved into Nav Bar tab; `LocalOptionIndent` = 0 in Settings; card headings/notes start at 14dp; accent swatches no ring;
  "Back to the usual order" greys out (`ActionRow(enabled)`); PaneScroll top rule uses `state.value + offset < titlePx`.
- Library: pill shapes, softer focus fill on swap toggles, "Abc" sort icon, short sort labels (wrap content, min 64dp), year spacing 2dp;
  dropdown close keeps the (hidden) menu until the button really has focus (`closing`); Back on tiles -> "All"; Back from a library -> nav bar (App.kt `backOpensRail = true`).
- Splash: word is wiped by the mark's own outline (DstOut of bloom_mark, 4px dilation) + rect left of its middle, instead of a disc.

Run 180 (unconfirmed, not tested on a device): library page round 3.
- Controls are rounded rectangles (ControlShape 6dp). Genres menu 150dp, sort menu 138dp; Any/All is one `SwapLabels` button; by-genre
  toggle icons sit in round highlights. Sort button stays in By genre mode with GenreSort (A-Z, Most/Least items = by each genre's total,
  Random). "Shuffle" renamed "Random". Count reads "n items".
- Menus: BackHandler lives inside the open menu (registered last = wins); closeMenu refocuses the button now and again 60 ms later.
- Grid: Up from any tile with a row above goes explicitly to the tile above (fixes jumping to the toolbar when scrolled down).
- Caption (name + year) in one tight column, 34dp.

Run 179 (unconfirmed, not tested on a device): library toolbar shrink, details buttons, Settings scroll, nav bar cursor.
- Library toolbar: 24dp controls, 10sp text; Segmented has a sliding highlight; poster/wide switch removed (posters only); one icon toggle
  (poster/thumbnail icon) swaps whole library <-> by genre; Up from top tiles goes to "All"; Any/All toggle + X clear button in the genres
  menu; genres button fixed width; Back closes a menu by focusing its button first (no flash on the toggle). Name/year under tiles 9.5sp.
- Banner/Details: progress line is drawn INSIDE Play/Resume (grows with it). Details uses `HeroPlayButton` (104dp) and a trailer icon button.
  Round icon buttons default background 0.09. Tabs smaller (11.5sp), page lowered a touch.
- Nav bar: cursor travels to -1.3 / n+0.3 (fully off the pill), position uses a spring (smooth when a key is held).
- Tiles: `open` stays true while a title is opening, so the poster doesn't fall back to the thumbnail.
- Settings: Statistics tab removed; Pane is now Column + verticalScroll (everything composed, so Down always finds a next row);
  PaneScroll(ScrollState); scale 0.88, margins 96dp; arrows have no circle (dim -> white/bigger on focus).
- Sign-in: Up from "Switch server" goes to the first profile. Search suggestions pills `small`.
- Note: in Lite mode the banner does not rotate (by design) and the first dot stays full. Held Up/Down cursor loss in Lite mode: not diagnosed.

Run 178 (unconfirmed, not tested on a device): library toolbar, search, splash, banner pause.
- Banner clock now pauses only in the nav bar, on the dots, or when scrolled off the banner (not on button presses).
- Splash: the word is wiped by a round front (disc + everything behind it cleared with BlendMode.Clear), not a square. Logo colours
  re-derived from the ORIGINAL art with a mild boost (saturation x1.22 + 0.03).
- Search: 6 result columns, bar 32dp, text 12sp.
- Library/Watchlist page: 8 posters per row with name + year under each; the Sort & filter panel is gone. Right of the title:
  All/Unwatched/Watched/Favourites segmented control, Genres dropdown (multi-select, "Any of these"/"All of these" = `genres` vs `feel`),
  Sort dropdown (each with an icon; hides, sliding, in "By genre" mode), poster/wide toggle, Library|By genre segmented toggle.
  Dropdown menus are overlays placed under their button (`anchors`); Back closes and refocuses the button.

Run 177 (unconfirmed, not tested on a device): banner clock, buttons, nav bar tweaks, Settings polish.
- Banner: one shared clock `HomeModel.heroProgress` (0..1) drives both the dots' fill and the rotation. It only runs while the remote is on
  the banner, not on the dots, not in the nav bar, and 1.5 s after the last move; otherwise it pauses. Dots fade their fill out when they
  stop being active (no more flash). Play button is translucent until focused (like the other banner buttons).
- Buttons app-wide (`QuietButton`): pill shape, sentence case, no letter spacing, 1.07 focus scale, like the banner's.
- Nav bar: top highlight removed (pill + circles), resting size 0.95, cursor leaves/returns faster (170 ms) and is clipped to the pill's
  rounded outline.
- Home tiles: opening a title no longer releases the preview (kept playing under the fade, stopped when Home is disposed).
- Settings: text scale 1.0, 64dp side margins, "Settings" and pane titles share style/height, account card smaller with chevron, tabs with
  icons (selected = same fill as the card, brighter on focus), cards use `Divided` (hairlines between rows), wider animated `Switch`,
  subtle arrows, `PaneScroll` BringIntoViewSpec keeps focus clear of the faded top and returns to the very top on the way up. "Nav Bar".

Run 176 (unconfirmed, not tested on a device): Settings overhaul, profile -> Settings, brighter logo, splash polish.
- Profile circle always opens Settings (the little menu is gone). Switch profile / sign out / change server live in Settings > Account.
- Settings rebuilt: big title, rounded profile card (avatar, name, server in accent colour) as the first tab, then Appearance, Nav bar
  (was Side bar), Playback, Subtitles, Statistics, About (Maintenance merged in). Each tab is one LazyColumn of rounded cards; the title
  scrolls away with the page and fades behind the pill (Offscreen layer + DstIn gradient in `Pane`).
- Appearance: accent, nav bar style dropdown, Theme & size / Featured / Detail / Top 10 as dim "Coming soon" rows, trimmed Home options,
  Home rows list with on/off + up/down arrows. "Posters under the remote" option removed from the UI.
- Home: rows no longer shuffle (fixed default order; custom order in `store.homeRowOrder`). Removed rows: chips, epic, unwatched, short.
- Nav bar tab: pinned libraries can be re-ordered (arrows) as well as given icons.
- Bloom mark / wordmark / launcher / banner PNGs saturation-boosted (originals were pale pink). Splash: eased intro with small scale-in,
  word follows the jellyfish slightly later, softer exit with a slight zoom.

Run 175 (unconfirmed, not tested on a device): nav bar tweaks, banner restyle, pins per server, More like this.
- Pill: resting size 0.88x, full size while the remote is in the bar. When the remote goes to Search/Profile the cursor
  carries on off the end of the pill (clipped by it) instead of fading, and slides back in from that side.
- Pinned libraries ("custom headings" in the pill) are now stored per server AND profile (`railPins:<server>:<user>`);
  an older list goes to the first server that asks, once. `AppState.railPins` is cleared on profile/server switch.
- Banner (Hero.kt): Play is a white pill (`HeroPlayButton`), then a heart (watchlist; `HomeModel.listed` keeps the state, and
  it refreshes the watchlist row), then a round Info button; resting backgrounds 10 % white (`RoundIconButton(background=)`).
  Dots: 7 shown, 4 dp, the active one a 20 dp pill that fills over `HeroRotateMs` (9 s); hover background 8 %.
  Banner crossfades shortened (backdrop 900 to 550 ms, text 700 to 450 ms) and rotation never fires while the remote is in
  the nav bar or within 2.5 s of a key press (was: could land on top of a move).
- Sub-line under the banner logo (Home and the details page share `BannerTitleInfo`) is greyer (0xFF9B9EA8).
- Pill and Search circle: stronger drop shadow (10 / 8 dp) and a thin top highlight (`TopHighlight` gradient border).
- More like this (`TopAwareGrid`): Right at a row end / Left at a row start now play the arrival click (the key is consumed
  there, so `NavSound.pressed` is called), and Left at the start of a row goes to the end of the row above.

Run 173 (unconfirmed, not tested on a device): navigation bar third round, and every page re-spaced for it.
- Pill: words only (no icons), constant size (items 26 dp, a touch above the old "active" size), each name has a fixed
  width so nothing resizes; the white cursor still slides, bright in the bar and dim out of it. Search and Profile circles are
  the same size as the pill's height (30 dp) and vertically centred with it.
- Layout constants in `ui/SideRail.kt`: `ContentStart` = `ContentEnd` = 22 dp (was 74 dp on the left, to clear the side bar);
  `PageTop` = 56 dp (was 30 dp) so every page header sits under the bar, left-aligned with the Search circle. The bar's own
  side padding is `ContentStart`. Every page uses these constants (Home, Search, Libraries, Library/Watchlist/Category,
  Settings, Details, Person), so they all moved together. Home's rows no longer fade under the left edge (no side bar).
- Settings → Appearance → Navigation bar: `pillStyle` (Store, mirrored in `AppState.pillStyle`): "text" (default),
  "icons", "iconsText", "sliding" (icons; the active item's name slides out). Applies live.
- Watch for: pages that are tall (Search keyboard, Settings) now have 26 dp less height under the header.

Run 172 (unconfirmed, not tested on a device): navigation bar, second round.
- The bar is now ONE element (`NavBarHost`, drawn in `BlushApp` above `AnimatedContent`), not one per screen, so it no
  longer fades with each tab change and is always there on main screens (it slides away on titles/player). Shared state
  is `NavBar` (`armed`, `focused`, `entry`, `toContent`), provided as `LocalNavBar`; `WithRail` is now only the screen's side
  (Up-at-top enters, `toContent` restores the remote, safety net).
- Smaller: pill items 24 dp, circles 26 dp, 10.5 sp names, 12 dp icons.
- Active vs not: remote in the bar = bright white cursor and the pill full size; out of it = cursor dim (30 %) and pill 0.9x.
- Remote on Search or Profile = nothing lit in the pill (cursor off, names closed). Search is just a circle that turns white;
  Profile is the picture filling the circle (no dark ring), growing a little with a white ring under the remote.
- Back from the bar returns to the screen (`BackHandler(enabled = nav.focused)`), and the cursor slides back to the current
  screen's item. Consequence: Back no longer leaves the app from Home (the Home button does); say if a double-Back exit
  is wanted.

Run 170 (unconfirmed, not tested on a device): navigation bar moved to the top.
- `ui/SideRail.kt`: the side bar is now `TopBar`. Search = circle top left (drop shadow), Profile = circle top right (no
  shadow), a pill between with Home, pinned libraries, Libraries, Watchlist. Each item is an icon; the active one gets a
  white cursor that slides along the pill (fractional `pos`, `openness(i)`) and its name slides out. Search's name slides out
  to the right, the profile's to the left, when the circle is active. OK on the profile opens `TileMenu`: Settings, Switch
  profile (Settings is no longer a bar item).
- Entering the bar: Back (as before), or Up when nothing above takes focus (`WithRail.onKeyEvent`). Left no longer enters it.
  Down leaves it back to where you were. Back again from the bar goes on as usual.
- The bar slides down from the top edge (`shown`); it rests visible only on Home at the top of the page (`showAtRest`),
  elsewhere it only appears when entered. Pages are NOT reformatted: `ContentStart`/`PageTop` are unchanged, so the bar
  overlaps page headings while it is open (formatting comes later).
- Stuck cursor when holding Up/Down on Home (reported): the held-key page scroll can outrun the rows being built, the row
  holding the remote is discarded and focus is lost. Reverted the faster held-Up/Down pace, and added a safety net in
  `WithRail`: once the remote has been used, if focus is in neither the page nor the bar for ~0.6 s (and no pop-up has the
  window) `backToContent()` puts it back. Applies to every tab page. Root cause in `goToRow` (early estimate scroll) not changed.
- Dropped the "posters open when you stop" mechanic (it felt unnatural): Settings now offers "Open straight away"
  (default) and "Stay as posters" (default in Lite); a saved "rest" choice counts as "now".

Run 169 (unconfirmed, NOT yet tested on a device; check the Actions run compiled): Home speed and row movement.
- Saved Home (`data/HomeCache.kt`, per profile, in cacheDir): the finished page is shown at once on the next launch
  (Continue watching is asked for first, 1.2 s at most) and brought up to date in one go when the server has answered.
  Within the same day its rows are reused, and only the rows that change during a day are fetched (`live` in `load()`).
- Home is the same all day: every random pick in `load()` uses `dice(n)`, seeded from the date and profile.
- Rows of the first screens are fetched first (6 at a time), the rest after (3 at a time).
- Cast index older than a day is used at once and renewed in the background (`Repo.credits()` / `scanCredits()`).
- First rows' pictures are requested the moment the rows are known. Poster tiles are filled with the poster's own
  colour (from its blurhash, `posterTint()`) until the poster arrives.
- OK held on a Home tile opens `TileMenu`: watched, watchlist, go to series/details, remove from Continue watching.
- Settings > Home: "Posters under the remote" (`tileOpen`: rest = default, now = old behaviour, posters = default in
  Lite), "Quicker row movement" (`quickNav`, default on; off = exactly the old key handling), "Row order"
  (`homeRowOrder`; empty = daily mix).
- Quick movement (`quickMove` in `HomeRowView`): focus is moved by the app, taps are queued (never dropped) and Left
  can no longer slip out to the side bar mid-row; a held Up/Down speeds up after 1 s.
- Not done: keeping extra rows/tiles built off-screen (needs an experimental Compose API that could not be checked
  without a compiler). "Because you watched", neighbour-thumbnail prefetch and freeing the preview player on leaving
  Home already existed.

Run 168 (unconfirmed): the audit's untraced UX points, traced and fixed where real.
- Library "By genre": a row that is full (24 titles) ends in a "View all" tile, which opens that genre (under the
  same filters) as a Category page; Back returns to the genre rows.
- Actor page: remembers the poster the remote was on (`gridMemory["person:<id>"]`) and returns to it after Back
  from a title; forgotten when the actor page itself is left with Back.
- "Surprise me": says "Couldn't find a film just now" for 3 s when nothing comes back, instead of doing nothing.
- Series with no episodes: the Episodes tab says "No episodes here yet."
- Player: paused the instant Back leaves it (sound used to run on through the 240 ms fade).
- Lite mode: screens swap at once (no cross-fade, no page fade-in). Ordinary mode is unchanged.
- Long overview on a title's page: no change needed, `ExpandableOverview` already opens the full text.
- Player header: the episode line under the logo ("S1 · E3 · Name") is now body-sized and white (it was the
  smallest, greyed style). The Next-episode button at the top right already existed (shown when there is one).

Run 167 (unconfirmed): the audit's "Compatibility" list (D1 to D8), the parts that could be done safely unseen.
- D1: the main player and the preview player send `Authorization: MediaBrowser Token="…"` on every request
  (`Repo.mediaHeaders()`), ready for Jellyfin 12, which stops accepting `api_key=` in addresses. `api_key=` is
  still added too, so nothing changes on older servers. **Not tested against a Jellyfin 12 server.**
- D3: devices with no Dolby Vision decoder tell the server not to send Dolby Vision profile 5 untouched
  (`VIDEO_RANGE_TYPE != DOVI` on hevc/av1 in `DeviceCapabilities.profile`). No change on devices that have one.
- D5: `android:enableOnBackInvokedCallback="false"` in the manifest (Back key handlers keep working on Android 16).
- Not changed: D2 (minSdk stays 28; Fire OS 6 untestable here), D4 (FFmpeg decoder still 1.9.0+1: couldn't check
  from the cloud session whether a build matching Media3 1.11 exists), D6 (audio output guesses: needs a
  surround system to test), D7 (player controls' bottom margin: a visible design change), D8 (repo is private).

Run 166 (unconfirmed; 165 failed to compile): the audit's "UI / UX" list (C1 to C5).
- C1: `LoadingDots` is still empty for the first 1.5 s, then shows a quiet "Loading…"; Libraries and the paged grids
  now use it while they wait (they drew nothing at all).
- C2: `Repo.libraries()` leaves out music, music-video, book, photo and playlist libraries (they opened empty).
- C3: Left on a title's Play button no longer goes Back (it does nothing). **This reverses an earlier deliberate
  choice**; restore the `app.back()` call in `DetailsScreen` if the owner wants it back.
- C4: already done in run 163 (plain-English player errors, one Back to leave).
- C5: the smallest text is half a point bigger (body 12, caption/kicker 10.5, button 11). Kept small on purpose:
  the owner prefers small text and several buttons have fixed widths.

Run 164 (unconfirmed): the audit's "Optimisation" list (B1 to B8).
- B1: the credits index (actors/directors/studios) is saved per profile in the cache folder (`credits-<server>-<user>.tsv`)
  and reused for 24 hours, so the whole-library scan no longer runs on every launch.
- B2: Home's rows are fetched six at a time, top of the page first (`Semaphore(6)` in `HomeModel.load`).
- B3: every poster tile asks for one width, `PosterTileWidth` (360), so a poster is downloaded once for all screens.
  WebP was considered and left out: it decodes slower than JPEG on a Fire Stick.
- B4: coming back to a grid asks for everything up to your place in one request (up to 600), not page after page.
- B5: "More like this" looks at about 90 candidates instead of 150.
- B6: splash trimmed by about 0.6 s when everything is ready. B7: no preview player is built when previews are off
  or Lite mode is on. B8: unused `media3-datasource-okhttp` removed; APK carries ARM libraries only (`abiFilters`).

0.3.80 (run 163, unconfirmed): fixes for the "Bugs and errors" list (A1 to A14) of the November code audit.
- A1: Home's load now belongs to `HomeModel` (its own scope, `ensureLoading()`), not the screen, so opening a title
  while Home is still filling in no longer cancels it and rebuilds Home on the way back. `AppState` calls
  `close()` on a Home it replaces.
- A2: grids in a shuffled order keep what they loaded while their page is on the back stack (`AppState.gridFeeds`,
  `PagedGrid(keep = …)`): every "View all" except the watchlist, and a library sorted by Shuffle. Dropped on Back
  from the page and whenever `gridMemory` is cleared.
- A3/A13: `FilteredPager` never returns a title twice and returns exactly the number asked for (extras are kept
  for the next page).
- A4: Left on Play goes back once (no key repeats, no second press during the fade). A10: OK on the heart does
  nothing on a series until its next episode is known. A12: banner Play ignores a second press mid look-up.
- A5: Back leaves an error screen at once. A7: after 5 minutes paused the screen is no longer held awake.
  A8: plain-English playback errors (code in brackets); Libraries says when the server can't be reached.
- A6: "More like this" cache, name index, search text and page memory are cleared on a profile/server change;
  side-bar pins are stored per profile (`railPins:<userId>`; the old list goes to the first profile to sign in).
- A9: the blank blocks above/below the built rows of a grid use `Modifier.tallSpace`, which has no height ceiling.
- A11: Continue watching keeps its row object when refreshed (place along the row kept unless the order changed).
- A14: "Change server" wording corrected.

0.2.0 (run 49; runs 47–48 were the same work, 47 failed to compile), Home previews round:
- Clip window (`previewWindow`): random 30–60 s, starting after 10:00 and ending before the halfway mark; if that
  doesn't fit, anywhere before halfway. Plays for its length, then fades sound and picture out.
- Faster start: server lookup from 250 ms (cached per title in `previewSources`), clip prepared paused from 400 ms,
  tile opens at 1.5 s, play() 120 ms later. **Key fix:** the wide layer (holding the TextureView) is kept at alpha
  ≥ 0.004 while a clip is attached — at alpha 0 HWUI never draws the TextureView, so its SurfaceTexture was never
  created and no frame could render until the tile opened (the 1–2 s second fade). Preview fade 200 ms in / 300 out.
- Louder: preview player decodes sound itself (`AudioMode.decodeHere = true`, so no passthrough and fades work) and
  runs a `LoudnessEnhancer` (+6 dB) on its session; 5.1→stereo downmix made dialogue quiet.
- Tile animation: `ExpandingPoster` uses `Animatable`s read only in `Modifier.layout` / `graphicsLayer` (no
  recomposition per frame); the poster stays composed underneath (it used to be removed when open and re-created
  on close → a blink); focus zoom origin follows the poster's centre (`FocusSurface(transformOrigin = …)`) so the
  left edge doesn't drift while opening/closing.
- Home no longer recomposes the whole screen per tile move: focus is read in `FocusWatcher`.
- Library sort/filters persist per library for the session (`AppState.libraryFilters`).
- Player: Back on the volume slider is handled by the slider (on key-up) and returns focus to the volume button;
  closing settings (Back on key-up, or Left) returns focus to the settings button (`focusWhenShown`). Acting on
  Back key-down let key-up reach the player's BackHandler, which hid the controls and lost focus.

Build 45: **renamed to Bloom** (a group of jellyfish; owner's working name, may change before any release).
- New logo: pink jellyfish mark + "bloom" in Manrope 800, no trailing dot (the old "blush." read like Booking.com).
  Square icon (mipmaps), banner, and `drawable-nodpi/bloom_wordmark.png` (used by `Wordmark()` on the sign-in
  screens). Build 46 swapped to the simpler mark (owner's pick "A"): flat #F4A6B8 half-dome (x18–82, y22–54) + three
  rounded lines (x 34/50/66), centred in the icon at ~64% of its height. Source SVGs aren't in the repo.
- Visible name, client name sent to Jellyfin, device profile name, Settings version line: "Bloom".
- CI artifact is now `bloom-apks` / `bloom-release.apk`.
- Deliberately unchanged: `applicationId`/package `app.blush.tv` (changing it = a separate app, lost sign-in and
  settings), signing key, prefs file, Kotlin names (BlushType, Blush.colors…), the "Blush" accent colour name.

Build 44 (unconfirmed):
- Details tabs: no highlight box (white text + accent underline only). Up from the tab content: the content Box is a
  `focusGroup` with `focusProperties { onExit = … }` that sends an Up exit to the current tab (focusRestorer didn't
  work: 2D search picked the tab above the tile).
- Blurred backgrounds (details lower half, person page): `components/Blur.kt` `BlurredImage` = 240×135 copy,
  3-pass box blur in a Coil `Transformation` (cached), scaled up; replaces the blocky 48px stretch.
- Player: settings card top-right; volume 0–150% (above 100% via `LoudnessEnhancer` on the player's audio
  session, created only while boosted; slider shows a notch at 100% and the boost in accent colour).
- Continue watching: one entry per series (`Repo.resume()` → `distinctBy { seriesId ?: id }`).
- Performance: Coil `allowRgb565(true)`; player clock no longer recomposes the whole screen (segment/credits via
  `derivedStateOf`); home credit index starts 1.2 s after load begins.
- Owner saw the player UI dim/brighten with an HDR film: probably HDR (TV tone-maps the whole picture, UI
  included, in HDR mode). Asked for the Playback info line to confirm; not an app fix if so.

Build 43 (unconfirmed), owner's details-page round (42 failed on a missing import):
- Details tabs: three looks (focused: white + accent underline + soft highlight; shown-but-not-focused: soft text +
  faint white line; others dim). Tab row has `focusRestorer(current tab)`, so Up from content returns to the
  current tab rather than the one above the tile.
- "More like this" = `Repo.moreLikeThis(item)`, max 14: candidates from same director(s), shared genres (150 by
  rating) and the server's similar list; scored director 10, writer 3, shared genre 3 + up to 3 for genre-mix
  overlap, top-6 cast 2 each, studio 1, tags up to 3, within 5 yrs 1.5 (10 yrs 0.75), rating nudge; needs ≥ 3.
  Home's "Because you watched" still uses the server's `similar()`.
- Home banner: `shownHero` only advances once the next title's backdrop (screen-sized request, `heroRequest`) and
  logo are in Coil's cache, so all parts change together; the following title is pre-loaded.
- Previews: clip goes into the (still hidden) tile as soon as it's prepared, starts at the nearest keyframe
  (`SeekParameters.CLOSEST_SYNC`, the main delay); leaving a tile pauses + mutes at once and keeps the frame in the
  closing tile for `TileCloseMs`, then stops; Home losing focus pauses the preview player (stray audio).
- Side bar / tiles: fades use `ModulateAlpha` / `drawBehind` alpha (no off-screen layers) for smoother animation.
- Library: switching layout keeps focus on the switch (`stayOnToolbar`). Watchlist subheading removed. Every page
  title at `PageTop` (30dp; Search field 4dp higher to line up). No "blush." loading mark: blank, then the page
  fades in (`Modifier.fadeInOnAppear`).
- Player: spinning accent arc while loading; OK on the timeline plays/pauses (or jumps to a scrubbed spot); the
  playhead stays on the line while scrubbing; settings panel is a smaller translucent floating card
  (`SidePanel(floating = true)`).

Build 41 (unconfirmed), owner's notes on 40:
- **Side bar Up/Down shut the bar** (real cause found): moving focus between two bar items made the Column's
  `onFocusChanged` report "no focus" for an instant mid-transfer, which disarmed the bar (`railArmed = false`) so the
  move failed and focus fell back to the page. Fixed by making the bar's Column a `focusGroup()` (so it stays
  ActiveParent during moves) and only disarming a frame later if focus has really gone.
- Right from an opened tile: `PivotScroll.paused` stops focus scrolling for that move, and the row does
  `animateScrollBy(poster width + gap)` with the same 320 ms ease as the tile closing (`TileCloseMs`), so the next
  tile glides into place instead of overshooting and jumping back.
- Previews: the server is asked while you're still on the poster (from 250 ms), the clip is prepared paused from
  700 ms, and the tile opens at 1.5 s with play() 250 ms later. Preview player buffers only 0.5 s before starting
  (`DefaultLoadControl` 3 s/20 s/0.5 s/1 s).

Build 40 (unconfirmed), owner's notes on 39:
- Side bar: Up/Down are handled by the bar itself (ordered list of item requesters), so focus can't slip back into the
  page (which also left a preview playing behind the "open" bar); once armed, every item is focusable (no more
  `expanded || selected` gating). Opens over 320 ms ease-out, closes 240 ms; labels slide in; the reveal value is
  read only in draw lambdas.
- Home tiles close smoothly too (300 ms width, 220 ms artwork) instead of snapping; the "close first, then move"
  key handler was removed, so focus moves straight away while the old tile shrinks.
- Smoothness: Continue-watching stills and tile expansion wait until the page has stopped scrolling; row fade-in
  only during the first 5 s of loading (no alpha layers while scrolling later); home rows prefetch 7 tiles
  (`LazyListPrefetchStrategy(nestedPrefetchItemCount = 7)`).

Build 39 (unconfirmed), owner's second Fire Stick round (run 38 was only the icon commit):
- Icons square again (see above).
- Home: widening tile no longer zooms (pictures drawn at final size, pinned left; wide art loads on focus).
  Banner artwork is two layers (`HeroBackdrop`): the next picture fades in only once loaded, so no dip to black.
  First load: banner text fades in, rows fade in once (`HomeModel.appeared`) and are published strictly top-down
  (`pending` set, 3 s deadline), reusing existing `HomeRow` objects. Long rows are an endless carousel to the right
  (`LoopCycles` = 40 rounds; tile keys are `tileKey(row, id, cycle)` and double as focus keys).
- Back on a main tab opens the side bar (`BackHandler` in `WithRail`, registered before the screen's own).
- Continue watching pushes Details (series page for episodes) under the Player, so Back goes Details → Home.
- Details opens immediately with the tile/hero's data (`Route.Details.preview`); screen changes fade the new screen
  over the old one (old one held 240 ms), removing the black flash on "More info".
- Player: logo (series logo for episodes) top-left instead of the title, name if no logo / it fails to load
  (`LogoImage(onFailed)`). Leaving the app (Home button) pauses, reports and closes the player (`ON_STOP`); Home's
  preview also stops on `ON_STOP`.
- Library: posters/wide and "By genre" are independent (`Store.libraryView` = Posters/Wide/Genres/GenresWide).
- Sign-in/server fields: the keyboard's Next/Done closes the keyboard and moves focus to the next field/button
  (`TvTextField(next = …)`); it no longer submits by itself.

Build 36 (unconfirmed), from the owner's first Fire Stick test of 0.1.35:
- Scrolling: home rows no longer mask through an off-screen layer (now a background-coloured wash at the left
  edge); rows only receive the open tile/preview when it's theirs, so other rows skip recomposing on each move;
  Continue watching waits 400 ms before starting the decoder for its still.
- Boot: the side bar only accepts focus when entered with Left (`railArmed` in `WithRail`), so it no longer grabs
  first focus while Home loads and flashes open.
- Player: top icons have no pop-up labels; controls hide after 3.5 s with a 650 ms fade, top/bottom bars drifting off;
  Back in the settings panel is handled by the panel itself (closes an open dropdown, else the panel) and focus is
  pulled back to Play/Pause with retries. Speed: passthrough (AC3/EAC3 etc. to the TV) can't be sped up, so
  `playback/AudioSink.kt` lets the sink refuse encoded audio while speed ≠ 1 and the audio track is re-selected,
  making the device decode it. Quality: choosing a cap below the file's bitrate forces the server to convert; the
  quality dropdown shows what's being sent now. Playback info shows the speed.
- Details banner laid out exactly like the home banner (`components/BannerInfo.kt` shared by both: left edge
  `ContentStart`, logo box, details line, description, buttons' bottom at 404dp; same backdrop shading).
- Continue watching: episodes show their own still only (no series logo); caption is "Series · S1:E3".
- Home rows wider than the screen wrap: Right on the last tile (or View all) goes back to the first.
- Side bar "b." / "blush." mark removed. Palette cooled (less red/purple): every dark tone shifted to a neutral
  blue-grey (background `#0C0D12`).

Owner notes on 0.1.35: previews good (a second to load is the server); playback excellent on everything tested.

Working (per the owner): connecting, profiles, home layout, search caret, side bar entry from most screens,
details page (basic), playback starts, Down/Up between the home banner and rows, previews play, Mac no longer hot.

Build 20 (confirmed): version label visible; playback info box works.

Build 32 (unconfirmed): polish before the first Fire Stick install (owner: "maybe 1 more revision").
- Home banner: logos larger and more even (area 22000, up to 340×120dp); Play/Resume fixed at 112dp wide.
- Side bar: Settings directly under the last item; a "b." mark (full "blush." when open) at the bottom.
- Details: Down from the banner goes to the *current* tab; tab underline always accent; banner description 2 lines.
- Person page: portrait 186dp wide, posters 8 to a row.

Build 31 (unconfirmed):
- Details: banner stack anchored to the bottom (just above the tabs); `focusProperties { down = firstTab }` on the
  banner so Down always lands on the first tab; tab labels keep one font weight (no width jumps); the Trailer button
  prefers any extra whose extraType/name/path says trailer, playing it in Blush.
- Person page: photo beside name + "N titles in your library" + 3-line bio; a quiet "Read more ›" link opens the full
  biography in a side panel that scrolls with Up/Down (Left/Back closes). Born/died line removed.
- Settings: Right from the sections always enters the options at the top (options pane is a focusGroup with a
  requester); Left from the options always returns to the current section. Text larger (`LocalPanelTextScale` 1.18
  for panel rows in Settings). Pinned libraries sit between Home and Libraries in the side bar.
- Home: preview fades in but vanishes instantly (no flash on the next tile); Continue watching remembers each tile's
  stream so its frame comes up faster; banner idle mode after 5 s.

Build 29 (unconfirmed):
- **Settings** is two panes: sections (Appearance, Home, Side bar, Playback, Subtitles, Account, About) on the
  left, options on the right as dropdowns/switches (`ToggleRow`, `Switch` in Panel.kt).
  Home: previews mode, number of genre rows, pinned genres (always shown), and on/off for every row type
  (`HomeRowOptions`; stored in `Store.hiddenHomeRows`); changes set `AppState.homeChanged`, which rebuilds Home the
  next time its tab is opened. Side bar: pin any library (`Store.railPins`, mirrored in `AppState.railPins`) with one
  of 8 icons (`Icons.pinIcons`, outline + filled).
- Side bar: the current item's icon is filled in (`*Filled` icons); pinned libraries appear after Watchlist and are
  highlighted when open (`WithRail(selectedLibrary = …)`).
- Server / sign-in / profiles restyled (`AuthFrame`: soft accent glow, centred 340dp form, quiet fields, full-width
  primary button). Fields use `focusProperties { down = … }` so Down goes to the next field, then the main button.
- Home: posters 116dp, wide tiles 186dp; tiles open after 1.5 s; Continue watching shows its frame almost at once;
  series preview S1E1; previews only start between 6% and 25% of the runtime (no spoilers).

Build 28 (unconfirmed): **Details page rebuilt** (`ui/details/DetailsScreen.kt`) after the owner's mockup:
- Two "magnet" positions in one hand-scrolled column (auto bring-into-view disabled with `NoAutoScroll`):
  the banner (logo pinned left via `LogoImage`, details, description, buttons, more artwork visible) and a
  full-screen lower half (tabs + content). Focus moving into either half snaps the page there; the lower half
  swaps the backdrop for a tiny stretched copy (a cheap blur that works on Android 11) plus a dark wash.
- Tabs: Episodes / In this collection / More like this (poster grid, 28 similar) / Extras (local trailers +
  special features, tab hidden when there are none) / Details (Prime-style: title + overview left, facts column,
  people column; names open the person page).
- Trailer button: a local trailer plays in the player, else the first online (YouTube) trailer opens via an
  ACTION_VIEW intent, with a message if nothing can open it.
- New `PersonScreen` (Route.Person): photo, born/died/age/place, biography with Read more, everything of theirs in
  the library. Search's People chips open it.
- Buttons rounder again (11dp).

Build 27 (unconfirmed):
- Home banner: 8 featured titles; dots are a sliding window of 5 that fade at the edges; buttons rounder (8dp);
  hero text has fixed heights and simply crossfades; after 10 s with no key presses on the banner the description
  fades and the logo + details settle into its place (any key restores).
- New home rows: On your watchlist, Starring <popular actor> (×2, from the credit index), More <genre> for you
  (last watched's genre), Hidden gems, Watch it again, From <big studio>, Epic watches; "Surprise me" at the bottom.
- Continue watching tiles fade into a paused still of the exact resume frame (preview player, forPreview).
- Row twitching: the page's PivotScroll now ignores corrections under 28dp.
- Library: grids are shifted so the left tile isn't clipped when it grows; toggle/genre button 28dp tall.
- Side panels (library filters, player settings): Left closes them, no X, title lined up with the rows.
- Subtitles: picture-based tracks (PGS/VobSub) can't be restyled; they're marked in the menu and the subtitles
  button prefers text tracks. The owner's film only had PGS (and on the emulator the server burns them in).

Build 26 (unconfirmed):
- Library toolbar: view controls pushed right; posters/wide is one toggle (`LayoutToggle`), "By genre" a separate
  pill. Filter panel keeps focus on the dropdown just used; grids don't grab focus while the panel is open.
- Search: no "Recently added" heading; new results always scroll the grid back to the top.
- Subtitles: one uniform look (`ui/player/SubtitleLook.kt`, Manrope semibold, embedded styles ignored), chosen in
  Settings → Subtitles (size, shadow/outline/box, colour) with a live preview. Subtitles confirmed working.
- Skip flash now in the centre of the screen.

Build 25 (unconfirmed):
- Libraries page shows each library's item count (accent colour) instead of its kind.
- **Library screen**: header with live count; toolbar = "Sort & filter" button (opens `FilterPanel`: sort,
  show all/unwatched/watched, favourites, genre, decade), a summary of what's applied, Clear, and a view switch
  (Posters 7-wide / Wide 4-wide / By genre rows; remembered in `Store.libraryView`).
- Shared panel pieces now live in `ui/components/Panel.kt` (`SidePanel`, `DropdownRow`, `OptionRow`): no white
  outlines, focus is a soft fill. Player settings use them too.
- Grids scroll fully back to the top when focus returns to their first row (fixes headings left cut off);
  `PagedGrid` cards now get their width from the grid.
- Search: titles first (no heading), then People, then extra rows; results arrive in stages and stay on screen
  until replaced (no "nothing matches" flash); people search never waits for the credit index; posters sized to
  fill the space.
- Banner dots: no white outline when focused. Volume slider: no outline, translucent.
- Playback info now includes a subtitles line (how they're delivered, whether the player picked them up), to
  diagnose the owner's "subtitles on but nothing shows".

Build 24 (unconfirmed):
- **Search**: quieter keyboard (30dp keys, transparent until focused), blinking caret, 5 posters a row (96dp),
  real-keyboard typing (emulator), recent searches (Store.recentSearches), query kept when coming back.
  Ranking: `Repo.credits()` builds a per-session index of everyone credited (actors + directors) and studios
  across all films/series (one paged request with People/Studios fields), so matches are ordered by how many
  titles they're in. A "People" strip shows headshots; picking one lists their titles (Back returns).
  Titles are ordered: name starts with the text, then a word does, then better-rated first.
- Home rows: Up/Down land on the tile lined up at the left (`HomeModel.focusRow`), a widened tile closes
  *before* Left/Right moves on (fixes the jump), tiles fade out under the side bar (DstIn gradient), rows
  scrolled out of view reset to their start.
- Player: skip shows a "−10 s/+10 s" flash (adds up on repeats) and loading dots only after 0.7 s of real
  buffering; settings panel is dropdown rows; subtitle icon fills in when on and every top icon shows a label
  when focused; external subtitles get the default flag and track choices are applied to converted streams too.
  **Subtitles/audio "not working correctly" was not reproduced: ask the owner exactly what happens.**

Build 23 (unconfirmed):
- CI builds only the release APK now (debug dropped to make the download smaller).
- **Player redesign** (owner's reference: a Prime Video-style screen): title top-left; top-right icons for
  subtitles on/off (`toggleSubtitles`: last used, else English, else first), volume (vertical slider popup,
  Up/Down, app-level `player.volume`) and settings (⋮). Bottom: elapsed · timeline · total, then back 10 /
  play-pause / forward 10. The timeline scrubs a marker (accelerating with hold) and seeks 450 ms after release.
  The ⋮ panel (`SettingsPanel`) holds subtitle track, audio track, quality (per-film bitrate cap, reloads the
  stream via `preparePlayback(maxBitrate = …)`), speed, and the playback info that used to sit on screen.
- Home: banner dots are focusable (Left/Right flick, Up back to buttons; Right from MORE INFO reaches them);
  bigger banner logo; tiles open out after ~2.2 s and close instantly (the closing animation caused the jump);
  the side bar collapses any open tile; returning from the side bar restores the scroll position exactly
  (the restore hook was being cleared after leaving Home once, which was the "moves up a row" bug); switching
  back to Home from another tab goes to the top (`HomeModel.goToTop`).

Build 22 (design pass, owner wants the app to look much more like Disney+, using a Disney+ home screenshot as reference):
- Smaller type scale everywhere (`BlushType`: body 11.5sp, title 14sp, headline 21sp, new `rowHeader` 12.5sp and
  `button` 10.5sp spaced capitals). Owner's rule: text too big and buttons too intrusive → keep things quiet.
- Primary/Secondary buttons are one quiet style: 30dp tall, translucent, small capitals, solid white when focused.
- Side bar: wider (64dp), icons centred and evenly spaced with no highlight box; focused icon grows and its label
  brightens.
- Home banner: smaller logo (max 220×84dp), 2-line description, small buttons, dots centred under the banner (no
  longer focusable; Right past "More info" flicks to the next title), banner taller (456dp) so the first row peeks.
- Player controls, search keyboard, profile picker and Settings swatches shrunk to match.

Build 21 changes (unconfirmed):
1. Home rows (except Continue watching) are **2:3 posters**; resting on one for ~1.2 s widens it to 16:9
   (`ExpandingPoster`), showing the backdrop + logo, then the preview fades in inside it.
2. Previews ask the server with `forPreview = true`, which skips the stereo audio-conversion rule, so surround
   films preview too. Collections preview one of their films. Files the device can't decode (10-bit HEVC on the
   emulator) still never preview, by design.
3. Removed the title/description summary that sat at the top while browsing rows.
4. The banner artwork now scrolls up with the list as one piece (no fade/shrink when moving down).
5. Focus going into the side bar no longer counts as leaving the banner; the banner buttons are remembered as the
   return point, so coming back from the bar doesn't jump to a row.
6. Empty Watchlist button (build 20), not yet confirmed.

Older open notes (emulator era):
- **Audio stutter / cut-out** in the emulator on Blade Runner (HEVC 10-bit HDR10, AAC 7.1). Confirmed by the info
  box: the emulator has no 10-bit HEVC decoder, so the Mac's Jellyfin server converts the whole video to H.264
  (with HDR tone-mapping) live, and can't keep up. Not an app bug. Options: test on the Fire Stick (hardware
  HEVC/HDR), turn on hardware acceleration (VideoToolbox) in Jellyfin's transcoding settings, or test with an
  8-bit SDR file in the emulator.
- Owner has seen more home-screen bugs, to be listed once core functions are solid.

Ideas the owner was offered for the player: trickplay thumbnails while scrubbing, chapters, playback speed,
zoom/aspect, audio sync offset, subtitle size/style, "Still watching?". None chosen yet.
Later: theme/accent picker exists in Settings; the details page needs a proper design pass.
