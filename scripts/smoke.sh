#!/usr/bin/env bash
# Emulator smoke test for Termux Neo.
#
# Does a CLEAN install (uninstall + install), because updating in place with `adb install -r` has been
# seen to break the shell on the emulator (SELinux domain changes and `exec login: Permission denied`).
# Then, in dark and light mode: launches the app, waits for the bootstrap, opens the command palette
# and the session drawer, takes screenshots and checks the log for crashes and exec denials.
#
# Usage: scripts/smoke.sh [--no-build] [--serial emulator-5554] [--out build/smoke]
# Only emulators are allowed as targets, so a physical phone can never be touched by accident.
set -euo pipefail

SERIAL="emulator-5554"
OUT="build/smoke"
BUILD=1
while [ $# -gt 0 ]; do
  case "$1" in
    --no-build) BUILD=0 ;;
    --serial) SERIAL="$2"; shift ;;
    --out) OUT="$2"; shift ;;
    -h|--help) sed -n '2,11p' "$0"; exit 0 ;;
    *) echo "unknown option: $1" >&2; exit 2 ;;
  esac
  shift
done

case "$SERIAL" in
  emulator-*) ;;
  *) echo "refusing to run on '$SERIAL': smoke tests only target emulators (emulator-NNNN)" >&2; exit 2 ;;
esac

cd "$(dirname "$0")/.."
ANDROID_HOME="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
ADB="$ANDROID_HOME/platform-tools/adb"
APK_DIR="app/build/outputs/apk/debug"
PKG="com.termux"
APK=""
mkdir -p "$OUT"

adb() { "$ADB" -s "$SERIAL" "$@"; }
step() { printf '\n== %s\n' "$*"; }
fail() { printf 'FAIL: %s\n' "$*" >&2; exit 1; }

"$ADB" devices | grep -q "^$SERIAL[[:space:]]*device" || fail "$SERIAL is not connected (start the emulator first)"

# Pick the APK matching the device ABI. The app ships native binaries (bootstrap, ncurses, curl),
# so an APK built for another ABI installs fine and then fails to exec anything.
pick_apk() {
  local abi apk
  abi="$(adb shell getprop ro.product.cpu.abi 2>/dev/null | tr -d '\r')"
  [ -n "$abi" ] || abi=arm64-v8a
  case "$abi" in
    x86_64) abi=x86_64 ;;
    x86) abi=x86 ;;
    armeabi-v7a) abi=armeabi-v7a ;;
    *) abi=arm64-v8a ;;
  esac
  for apk in "$APK_DIR"/*"_$abi.apk"; do
    if [ -f "$apk" ]; then APK="$apk"; echo "  using $(basename "$apk") for abi $abi"; return 0; fi
  done
  for apk in "$APK_DIR"/*_universal.apk; do
    if [ -f "$apk" ]; then APK="$apk"; echo "  no $abi build, falling back to $(basename "$apk")"; return 0; fi
  done
  return 1
}

if [ "$BUILD" = 1 ]; then
  step "build"
  if [ -z "${JAVA_HOME:-}" ]; then
    for jdk in "$HOME"/Library/Java/JavaVirtualMachines/*/Contents/Home /usr/lib/jvm/java-17-*; do
      [ -x "$jdk/bin/java" ] && JAVA_HOME="$jdk" && break
    done
    export JAVA_HOME
  fi
  export ANDROID_HOME
  ./gradlew assembleDebug --console=plain -q
fi
pick_apk || fail "no APK in $APK_DIR (run without --no-build)"
[ -f "$APK" ] || fail "missing $APK"

shot() { adb exec-out screencap -p > "$OUT/$1.png"; echo "  saved $OUT/$1.png"; }

wait_for_bootstrap() {
  local i
  for i in $(seq 1 60); do
    adb shell run-as "$PKG" ls files/usr/bin/bash >/dev/null 2>&1 && return 0
    sleep 5
  done
  return 1
}

run_mode() {
  local mode="$1" night="$2"
  step "clean install ($mode)"
  adb shell cmd uimode night "$night" >/dev/null
  adb uninstall "$PKG" >/dev/null 2>&1 || true
  adb install "$APK" >/dev/null
  adb logcat -c
  adb shell am start -n "$PKG/.app.TermuxActivity" >/dev/null
  wait_for_bootstrap || fail "bootstrap did not finish within 5 minutes ($mode)"
  sleep 8
  shot "$mode-terminal"

  step "command palette ($mode)"
  adb shell input keycombination 113 57 43   # Ctrl+Alt+O
  sleep 1.5
  shot "$mode-palette"
  adb shell input keyevent 4                  # Back closes the palette
  sleep 1

  step "session drawer ($mode)"
  adb shell input keycombination 113 57 22   # Ctrl+Alt+Right
  sleep 1.5
  shot "$mode-drawer"
  adb shell input keycombination 113 57 21   # Ctrl+Alt+Left closes it
  sleep 1

  step "log checks ($mode)"
  if adb logcat -d 2>/dev/null | grep -E "FATAL EXCEPTION" | grep -q .; then
    adb logcat -d 2>/dev/null | grep -A12 "FATAL EXCEPTION" | head -30 >&2
    fail "app crashed ($mode)"
  fi
  if adb logcat -d 2>/dev/null | grep -E "avc: +denied.*execute_no_trans.*$PKG" | grep -q .; then
    fail "exec of shell binaries was denied by SELinux ($mode); reinstall cleanly"
  fi
  echo "  no crashes, no exec denials"
}

run_mode dark yes
run_mode light no
adb shell cmd uimode night yes >/dev/null   # leave the emulator in dark mode

step "done"
echo "Screenshots in $OUT/. Review them: terminal, palette and drawer in dark and light."
