#!/usr/bin/env bash
# Remote control and screenshots for the TV over adb.
#
#   ./tv.sh shot [name]          save a screenshot to shots/<name>.png (default: timestamp)
#   ./tv.sh key KEY [KEY...]     press keys: home back up down left right ok menu play wake sleep
#                                (or any Android KEYCODE_* name)
#   ./tv.sh nav KEY... -- name   press keys, wait, then screenshot
#   ./tv.sh open PACKAGE         launch an app
#   ./tv.sh top                  show which app/screen is in front

set -uo pipefail
cd "$(dirname "$0")" || exit 1
TV="${TV:?set TV to the adb address of the TV, e.g. TV=192.168.1.50:5555}"
DELAY="${DELAY:-0.6}"

adb connect "$TV" >/dev/null 2>&1
a() { adb -s "$TV" "$@" </dev/null; }

keycode() {
  case "$1" in
    home) echo KEYCODE_HOME ;; back) echo KEYCODE_BACK ;; up) echo KEYCODE_DPAD_UP ;;
    down) echo KEYCODE_DPAD_DOWN ;; left) echo KEYCODE_DPAD_LEFT ;; right) echo KEYCODE_DPAD_RIGHT ;;
    ok|enter|select) echo KEYCODE_DPAD_CENTER ;; menu) echo KEYCODE_MENU ;;
    play) echo KEYCODE_MEDIA_PLAY_PAUSE ;; wake) echo KEYCODE_WAKEUP ;; sleep) echo KEYCODE_SLEEP ;;
    KEYCODE_*) echo "$1" ;;
    *) echo "unknown key: $1" >&2; return 1 ;;
  esac
}

press() { for k in "$@"; do a shell input keyevent "$(keycode "$k")" || exit 1; sleep "$DELAY"; done; }

shot() {
  mkdir -p shots
  local name="${1:-$(date +%H%M%S)}"
  a exec-out screencap -p > "shots/$name.png" && echo "shots/$name.png"
}

case "${1:-}" in
  shot) shot "${2:-}" ;;
  key) shift; press "$@" ;;
  nav)
    shift; keys=()
    while [[ $# -gt 0 && "$1" != "--" ]]; do keys+=("$1"); shift; done
    [[ "${1:-}" == "--" ]] && shift
    press "${keys[@]}"; sleep 1.5; shot "${1:-}" ;;
  open) a shell monkey -p "$2" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 3; echo "opened $2" ;;
  top) a shell dumpsys activity activities | tr -d '\r' | grep -m1 mResumedActivity | sed 's/.* u0 //; s/ t[0-9]*}//' ;;
  *) sed -n '2,10p' "$0"; exit 1 ;;
esac
