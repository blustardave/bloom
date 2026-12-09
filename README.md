# Bloom

A Jellyfin app for Fire TV, built for a smooth, Disney+-style experience with a remote.

- "Who's watching?" profiles from your Jellyfin users (password or Quick Connect sign-in)
- Home with a random film from your library, your libraries, Continue watching, Next up and new arrivals
- Details pages with seasons and episodes, favourites (your Watchlist) and watched toggles
- A player built on Media3 with the FFmpeg audio decoder, so DTS, TrueHD and friends play without converting. Anything the Fire Stick genuinely can't play is converted by your server on the fly
- Audio and subtitle switching, skip intro/recap (needs your server to detect intros), next episode
- Search with an on-screen keyboard, library grids, and a choice of accent colours in Settings

## Getting the app

Every change to the TV app pushed to `main` is built automatically, and the newest build replaces the files on the
**latest** release: https://github.com/blustardave/bloom/releases/tag/latest

1. Open that page and, under **Assets**, download **bloom-release.apk**. It goes straight into Downloads, no unzipping.
2. The same page has **Bloom-mac.zip**, the Mac app (only rebuilt when the Mac build is run by hand).

The release notes say which version each file is.

## Trying it on a Mac (Android TV emulator)

1. Install [Android Studio](https://developer.android.com/studio) and open it.
2. On the welcome screen choose **More Actions → Virtual Device Manager**, then **+** (Create device).
3. Pick the **TV** category → **Television (1080p)** → Next.
4. Choose a system image with API level 30 or newer (download it if needed) → Next → Finish.
5. Press ▶ next to the new TV to start it.
6. Drag `bloom-release.apk` onto the emulator window. It installs in a few seconds, and Bloom appears in the TV's apps row.

Use the arrow keys, Enter and Esc (back) as the remote.

When it asks for your server, use your Mac's network address (for example `192.168.1.20:8096`), not `localhost`.

## Installing on the Fire Stick

One-time setup on the Fire Stick:

1. **Settings → My Fire TV → About**, then click the device name (e.g. "Fire TV Stick 4K") 7 times until it says you're a developer.
2. Go back to **Settings → My Fire TV → Developer options**: turn on **ADB debugging**, and **Install unknown apps** (or **Apps from unknown sources**).
3. **Settings → My Fire TV → About → Network** and note the **IP address**.
4. Make sure the Fire Stick and the computer running Jellyfin are on the same Wi-Fi network.

Then on the Mac, in Terminal (the `adb` tool comes with Android Studio):

```sh
~/Library/Android/sdk/platform-tools/adb connect 192.168.1.50   # your Fire Stick's IP
~/Library/Android/sdk/platform-tools/adb install -r ~/Downloads/bloom-release.apk
~/Library/Android/sdk/platform-tools/adb shell cmd package compile -m speed -f app.blush.tv
```

The first time, the Fire Stick asks you to allow the connection; tick **Always allow** and choose OK.
Bloom then shows up under **Your Apps & Channels**. Installing a newer build the same way keeps your sign-in.
The last command makes scrolling much smoother; every install undoes it, so run it after each install.

## Building locally

Open the folder in Android Studio and press Run, or in Terminal:

```sh
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"   # Android Studio's own Java
./gradlew assembleRelease
```

You need a `local.properties` file with `sdk.dir=/Users/<you>/Library/Android/sdk` (Android Studio creates it; it's not
committed). The APK lands in `app/build/outputs/apk/release/`.

To build and put it straight on the Fire Stick, add `firestick.ip=<its address>` to `local.properties` and run
`scripts/firestick.sh`. These builds show as "0.3.N-local" in Settings and install over GitHub builds (and the next GitHub
build installs over them). A plain `./gradlew assembleRelease` build won't install over anything.

Manrope font © The Manrope Project Authors, used under the SIL Open Font License (see `licenses/`).
