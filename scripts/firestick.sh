#!/usr/bin/env bash
# Build Bloom on this Mac and install it on the Fire Stick, over whatever is there (sign-in and settings kept).
#
#   scripts/firestick.sh
#
# Needs, in local.properties (gitignored, never committed: this repo is public):
#   sdk.dir=/Users/<you>/Library/Android/sdk
#   firestick.ip=<the Fire Stick's address>      (Fire Stick: Settings > My Fire TV > About > Network)
#
# The build is marked "0.3.N-local" in Settings. Its version code is the newest GitHub build's number (or what's on the
# stick, if higher), so it installs over a GitHub build, and the next GitHub build installs over it.
set -euo pipefail

cd "$(dirname "$0")/.."
REPO=blustardave/bloom
PKG=app.blush.tv

say() { printf '\n\033[1m==> %s\033[0m\n' "$*"; }
fail() { printf '\n\033[31mStopped: %s\033[0m\n' "$*" >&2; exit 1; }

prop() { [ -f local.properties ] && sed -n "s/^$1=//p" local.properties | tail -1 | tr -d '[:space:]' || true; }

SDK="$(prop sdk.dir)"; SDK="${SDK:-$HOME/Library/Android/sdk}"
ADB="$SDK/platform-tools/adb"
[ -x "$ADB" ] || fail "adb not found at $ADB. Is Android Studio's SDK installed?"

IP="$(prop firestick.ip)"
[ -n "$IP" ] || fail "no firestick.ip in local.properties. Add a line like: firestick.ip=192.168.1.50"
case "$IP" in *:*) TARGET="$IP" ;; *) TARGET="$IP:5555" ;; esac

if [ -z "${JAVA_HOME:-}" ]; then
  export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
fi
[ -x "$JAVA_HOME/bin/java" ] || fail "Java not found at $JAVA_HOME. Is Android Studio installed?"

# --- Connect first, so a sleeping or unreachable stick is found before a 2-minute build ---
connect() { "$ADB" connect "$TARGET" 2>&1 || true; }

state() { "$ADB" -s "$TARGET" get-state 2>/dev/null || true; }

say "Connecting to the Fire Stick"
out="$(connect)"; echo "$out"
if [ "$(state)" != device ] && echo "$out" | grep -qiE 'no route to host|failed to connect|connection refused|timed out'; then
  # macOS Local Network privacy can leave adb's background server unable to reach the network: restart it once.
  say "Couldn't reach it; restarting adb and trying once more"
  "$ADB" kill-server >/dev/null 2>&1 || true
  sleep 1
  out="$(connect)"; echo "$out"
fi
for _ in 1 2 3 4 5 6 7 8 9 10; do
  s="$(state)"
  [ "$s" = device ] && break
  if "$ADB" devices | grep -q "^$TARGET[[:space:]]*unauthorized"; then
    echo "The Fire Stick is asking to allow this Mac: tick \"Always allow\" and choose OK on the TV."
  fi
  sleep 2
done
[ "$(state)" = device ] || fail "can't connect to $TARGET. Check the Fire Stick is on, on the same Wi-Fi, and that
ADB debugging is on (Settings > My Fire TV > Developer options). If the address changed, update firestick.ip."

# --- Version code: newest GitHub build, or what's installed if that's higher ---
installed="$("$ADB" -s "$TARGET" shell dumpsys package "$PKG" 2>/dev/null | sed -n 's/.*versionCode=\([0-9]*\).*/\1/p' | head -1 || true)"
run="$(gh api "repos/$REPO/actions/workflows/build.yaml/runs?branch=main&per_page=1" --jq '.workflow_runs[0].run_number' 2>/dev/null || true)"
github=""; [ -n "$run" ] && github=$((run + 236))
code=0
for c in "$installed" "$github"; do [ -n "$c" ] && [ "$c" -gt "$code" ] && code=$c; done
[ "$code" -gt 0 ] || fail "couldn't work out a version number (GitHub not reachable and Bloom not on the stick)."
echo "On the stick: ${installed:-not installed}; newest GitHub build: ${github:-unknown}; this build: $code (0.3.$((code - 83))-local)"

# --- Build ---
say "Building (about 2 minutes)"
./gradlew :app:assembleRelease -PbloomLocalBuild="$code" --console=plain -q
APK="$(ls -t app/build/outputs/apk/release/*.apk | head -1)"
[ -f "$APK" ] || fail "the build finished but no APK was found."

# --- Install and compile ---
say "Installing"
"$ADB" -s "$TARGET" install -r "$APK"

say "Compiling ahead of time (smoother scrolling)"
"$ADB" -s "$TARGET" shell cmd package compile -m speed -f "$PKG"

say "Done: Bloom 0.3.$((code - 83))-local is on the Fire Stick"
