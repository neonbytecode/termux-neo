#!/usr/bin/env bash
# Capture every Neo UI design on compact, medium, and large emulator windows in light and dark.
# The app must already be installed and bootstrapped. Only emulator targets are accepted.
set -euo pipefail

SERIAL="emulator-5554"
OUT="build/visual-matrix"
while [ $# -gt 0 ]; do
  case "$1" in
    --serial) SERIAL="$2"; shift ;;
    --out) OUT="$2"; shift ;;
    -h|--help) sed -n '2,5p' "$0"; exit 0 ;;
    *) echo "unknown option: $1" >&2; exit 2 ;;
  esac
  shift
done

case "$SERIAL" in
  emulator-*) ;;
  *) echo "refusing to run on '$SERIAL': visual tests only target emulators" >&2; exit 2 ;;
esac

cd "$(dirname "$0")/.."
ANDROID_HOME="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
ADB="$ANDROID_HOME/platform-tools/adb"
PKG="com.termux"
PREF_FILE="$OUT/neo_ui_design.xml"
ORIGINAL_PREF="$OUT/original-neo-ui-design.xml"
PREF_PRESENT=0
mkdir -p "$OUT"

adb() { "$ADB" -s "$SERIAL" "$@"; }
wait_for_termux() {
  local attempt state
  for attempt in $(seq 1 30); do
    state="$(adb shell dumpsys activity activities 2>/dev/null || true)"
    if printf '%s' "$state" | grep -Eq 'mResumedActivity.*com\.termux/.app\.TermuxActivity|topResumedActivity=.*com\.termux/.app\.TermuxActivity'; then
      sleep 1
      return 0
    fi
    sleep 0.5
  done
  echo "TermuxActivity did not resume on $SERIAL" >&2
  adb shell dumpsys activity activities | grep -E 'mResumedActivity|topResumedActivity' >&2 || true
  return 1
}
restore() {
  adb shell am force-stop "$PKG" >/dev/null 2>&1 || true
  if [ "$PREF_PRESENT" = 1 ] && [ -f "$ORIGINAL_PREF" ]; then
    adb shell "run-as $PKG sh -c 'cat > /data/user/0/$PKG/shared_prefs/neo_ui_design.xml'" < "$ORIGINAL_PREF" || true
  else
    adb shell run-as "$PKG" rm -f shared_prefs/neo_ui_design.xml >/dev/null 2>&1 || true
  fi
  adb shell wm size reset >/dev/null 2>&1 || true
  adb shell wm density reset >/dev/null 2>&1 || true
  adb shell settings put system font_scale 1.0 >/dev/null 2>&1 || true
  adb shell cmd uimode night yes >/dev/null 2>&1 || true
  adb shell am start -n "$PKG/.app.TermuxActivity" >/dev/null 2>&1 || true
}
trap restore EXIT

"$ADB" devices | grep -q "^$SERIAL[[:space:]]*device" || { echo "$SERIAL is not connected" >&2; exit 3; }
adb shell run-as "$PKG" test -x files/usr/bin/bash || {
  echo "Install and bootstrap the app first with scripts/smoke.sh." >&2
  exit 4
}
if adb shell run-as "$PKG" test -f shared_prefs/neo_ui_design.xml; then
  adb exec-out run-as "$PKG" cat shared_prefs/neo_ui_design.xml > "$ORIGINAL_PREF"
  PREF_PRESENT=1
fi

set_design() {
  local design="$1"
  printf '%s\n' '<?xml version="1.0" encoding="utf-8" standalone="yes" ?>' \
    '<map>' "    <string name=\"design\">$design</string>" '</map>' > "$PREF_FILE"
  adb shell am force-stop "$PKG" >/dev/null
  adb shell run-as "$PKG" mkdir -p shared_prefs
  adb shell "run-as $PKG sh -c 'cat > /data/user/0/$PKG/shared_prefs/neo_ui_design.xml'" < "$PREF_FILE"
}

capture_surface() {
  local prefix="$1"
  adb exec-out screencap -p > "$OUT/$prefix-terminal.png"
  adb shell input keycombination 113 57 43
  sleep 1
  adb exec-out screencap -p > "$OUT/$prefix-palette.png"
  adb shell input keyevent 4
  adb shell input keycombination 113 57 22
  sleep 1
  adb exec-out screencap -p > "$OUT/$prefix-drawer.png"
  adb shell input keycombination 113 57 21
}

for viewport in compact medium large; do
  case "$viewport" in
    compact) adb shell wm size 1080x1920 >/dev/null; adb shell wm density 420 >/dev/null ;;
    medium) adb shell wm size 1600x2560 >/dev/null; adb shell wm density 320 >/dev/null ;;
    large) adb shell wm size 1920x1200 >/dev/null; adb shell wm density 240 >/dev/null ;;
  esac
  for mode in dark light; do
    [ "$mode" = dark ] && night=yes || night=no
    adb shell cmd uimode night "$night" >/dev/null
    for design in neo morphism_glass aurora_studio mono_terminal solarized_focus high_contrast; do
      set_design "$design"
      adb shell am start -n "$PKG/.app.TermuxActivity" >/dev/null
      wait_for_termux
      capture_surface "$design-$viewport-$mode"
    done
  done
done

echo "Captured 108 screenshots in $OUT"
