#!/usr/bin/env bash
# Read-only checks before running debloat.sh. Changes nothing on the TV.
# For each package in debloat.sh: is it running, is it persistent or sharing a
# user ID with other apps, and which other processes are bound to its services
# or using its content providers right now.

set -uo pipefail
cd "$(dirname "$0")" || exit 1

TV="${TV:?set TV to the adb address of the TV, e.g. TV=192.168.1.50:5555}"
adb_sh() { adb -s "$TV" shell "$@" </dev/null 2>&1 | tr -d '\r'; }

adb connect "$TV" >/dev/null 2>&1
adb -s "$TV" get-state >/dev/null 2>&1 || { echo "Can't reach the TV at $TV"; exit 1; }

# Package names from debloat.sh's arrays (indented lines that start with a package name).
# (while-read instead of mapfile: macOS ships bash 3.2)
PKGS=()
while read -r p; do PKGS+=("$p"); done < <(grep -oE '^  com\.amazon\.[A-Za-z0-9_.]+' debloat.sh | tr -d ' ')

HOME_APPS=$(adb_sh cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.HOME | grep / | sed 's#/.*##' | sort -u | tr '\n' ' ')
echo "Home screen apps: $HOME_APPS"
echo

# Snapshot every service binding and provider connection once.
# Services: "* ServiceRecord{... u0 pkg/.Svc}" blocks list clients as "client=ProcessRecord{id pid:proc/uid}".
# Providers: "* ContentProviderRecord{... u0 pkg/.Prov}" blocks list clients as "-> pid:proc/uid".
SERVICES=$(adb_sh dumpsys activity services)
PROVIDERS=$(adb_sh dumpsys activity providers)

# Processes (other than the package's own) bound to its services or connected to its providers.
clients() {
  local p="$1"
  {
    awk -v p="$p" '
      /^ *\* ServiceRecord\{/ { inblk = (index($0, " " p "/") > 0) }
      inblk && /client=ProcessRecord\{/ { match($0, /client=ProcessRecord\{[^}]*\}/); print substr($0, RSTART, RLENGTH) }
    ' <<<"$SERVICES" | awk '{print $2}'
    awk -v p="$p" '
      /^ *\* ContentProviderRecord\{/ { inblk = (index($0, " " p "/") > 0) }
      inblk && /^ *-> [0-9]+:/ { print $2 }
    ' <<<"$PROVIDERS"
  } | sed 's#^[0-9]*:##; s#/.*##; s#}$##' | grep -v "^$p\(:.*\)\{0,1\}$" | sort -u | tr '\n' ' '
}

printf '%-38s %-8s %-11s %s\n' PACKAGE RUNNING RISK-FLAGS "USED BY (right now)"
for p in "${PKGS[@]}"; do
  info=$(adb_sh dumpsys package "$p")
  if ! grep -q "Package \[$p\]" <<<"$info"; then
    printf '%-38s %s\n' "$p" "not installed"; continue
  fi

  running=no; [[ -n "$(adb_sh pidof "$p")" ]] && running=yes

  flags=""
  grep -q "flags=\[.*PERSISTENT" <<<"$info" && flags+="persistent "
  if grep -q "sharedUser=.*android.uid.system" <<<"$info"; then flags+="system-uid "
  elif grep -q "sharedUser=" <<<"$info"; then flags+="shared-uid "; fi
  grep -qw "$p" <<<"$HOME_APPS" && flags+="HOME "
  [[ -z "$flags" ]] && flags="-"

  users="$(clients "$p")"
  [[ -z "$users" ]] && users="-"

  printf '%-38s %-8s %-11s %s\n' "$p" "$running" "$flags" "$users"
done
