#!/usr/bin/env bash
# Read Bloom's own log from the Fire Stick over adb: errors (what Settings → Recent errors lists) and crashes, tag "Bloom".
#
#   scripts/logs.sh            print what's in the stick's log now, then stop
#   scripts/logs.sh -f         keep printing new lines as they happen (Ctrl+C to stop)
#   scripts/logs.sh --restart  restart Bloom first: at start-up it repeats the saved crash and the whole Recent errors
#                              list, so this gets everything even if the stick's log has moved on (closes Bloom on the TV)
#   scripts/logs.sh --all      everything Bloom's process logged (other tags too, e.g. BloomReport, ExoPlayer), not just "Bloom"
#
# Uses firestick.ip from local.properties, like scripts/firestick.sh. Logs can contain server addresses and titles: keep
# them in the conversation, never in the repo.
set -euo pipefail

cd "$(dirname "$0")/.."
PKG=app.blush.tv

fail() { printf '\033[31mStopped: %s\033[0m\n' "$*" >&2; exit 1; }
prop() { [ -f local.properties ] && sed -n "s/^$1=//p" local.properties | tail -1 | tr -d '[:space:]' || true; }

SDK="$(prop sdk.dir)"; SDK="${SDK:-$HOME/Library/Android/sdk}"
ADB="$SDK/platform-tools/adb"
[ -x "$ADB" ] || fail "adb not found at $ADB."
IP="$(prop firestick.ip)"
[ -n "$IP" ] || fail "no firestick.ip in local.properties."
case "$IP" in *:*) TARGET="$IP" ;; *) TARGET="$IP:5555" ;; esac

follow=0; restart=0; all=0
for a in "$@"; do
  case "$a" in
    -f|--follow) follow=1 ;;
    --restart) restart=1 ;;
    --all) all=1 ;;
    *) fail "unknown option $a (use -f, --restart or --all)" ;;
  esac
done

state() { "$ADB" -s "$TARGET" get-state 2>/dev/null || true; }
if [ "$(state)" != device ]; then
  "$ADB" connect "$TARGET" >/dev/null 2>&1 || true
  sleep 1
fi
[ "$(state)" = device ] || fail "can't reach the Fire Stick at $TARGET. If it says \"No route to host\", run
scripts/firestick.sh from the Terminal app once (macOS only lets Terminal reach the network for adb)."

if [ "$restart" = 1 ]; then
  "$ADB" -s "$TARGET" shell am force-stop "$PKG"
  "$ADB" -s "$TARGET" shell monkey -p "$PKG" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
  sleep 4
fi

mode=(-d); [ "$follow" = 1 ] && mode=()
if [ "$all" = 1 ]; then
  pid="$("$ADB" -s "$TARGET" shell pidof "$PKG" | tr -d '\r' || true)"
  [ -n "$pid" ] || fail "Bloom isn't running on the stick, so its other log lines can't be picked out. Open it, or use --restart."
  exec "$ADB" -s "$TARGET" logcat ${mode[@]+"${mode[@]}"} -v time --pid="$pid"
else
  exec "$ADB" -s "$TARGET" logcat ${mode[@]+"${mode[@]}"} -v time -s Bloom:V
fi
