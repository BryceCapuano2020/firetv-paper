#!/usr/bin/env bash
# Remove ads and tracking from a Fire TV over adb. Everything here can be undone.
#
# Usage:
#   ./debloat.sh            preview only (default): shows what would change
#   ./debloat.sh apply      disable the packages and apply the settings
#   ./debloat.sh restore    re-enable everything and undo the settings
#   ./debloat.sh status     show which listed packages are enabled or disabled
#   ./debloat.sh health     wake the TV, go Home, check the home screen and internet still work
#
# Set TV=ip:port to the TV's adb address.
# Set WITH_OTA=1 to also block Amazon system updates (see OTA_PACKAGES).
# Set WITH_RECS=1 to also disable home-screen recommendations (see RECS_PACKAGES).
# Set WITH_DNS=1 to also set ad-blocking private DNS (see docs/fire-os-notes.md for the power-loss risk).

set -uo pipefail

TV="${TV:?set TV to the adb address of the TV, e.g. TV=192.168.1.50:5555}"
MODE="${1:-preview}"
WITH_OTA="${WITH_OTA:-0}"
WITH_RECS="${WITH_RECS:-0}"
WITH_DNS="${WITH_DNS:-0}"

# Ads, sponsored content and promos
AD_PACKAGES=(
  com.amazon.ftvads.deeplinking       # opens ads from the home screen [protected on Fire OS 8.1.8.5]
  com.amazon.hybridadidservice        # advertising ID service
  com.amazon.kso.blackbird            # sponsored screensaver/home ads
  com.amazon.shoptv.client            # Amazon shopping on TV
  com.amazon.sneakpeek                # autoplay previews on home
  com.amazon.minitv.android.app       # Amazon miniTV (ad-supported)
  com.amazon.tv.democontent.provider  # store demo content
  com.amazon.tv.easyupgrade           # upgrade promos
  com.amazon.tv.earlyaccess           # early-access promos
  com.amazon.tv.releasenotes          # "what's new" popups
  com.amazon.storm.lightning.tutorial # tutorial popups
  com.amazon.tmm.tutorial             # tutorial popups
)

# Tracking, telemetry and on-screen content recognition
TRACKING_PACKAGES=(
  com.amazon.tv.acr                   # automatic content recognition: identifies what's on screen, including HDMI and antenna
  com.amazon.device.metrics           # usage metrics [protected on Fire OS 8.1.8.5]
  com.amazon.wirelessmetrics.service  # Wi-Fi metrics
  com.amazon.device.telemetry.emitter # telemetry
  com.amazon.device.crashmanager      # crash report uploads [protected on Fire OS 8.1.8.5]
  com.amazon.device.logmanager        # log uploads [protected on Fire OS 8.1.8.5]
  com.amazon.dp.logger                # logging
  com.amazon.neo.minerva.logcat       # log collection
  com.amazon.perfcollection           # performance data collection
  com.amazon.ceviche                  # event tracking provider
)

# Amazon apps the household doesn't use; they also start in the background now and then
UNUSED_PACKAGES=(
  com.amazon.tahoe                    # Amazon Kids
  com.amazon.spiderpork               # Amazon Luna
  com.amazon.bueller.photos           # Amazon Photos
  com.amazon.cloud9                   # Amazon Silk browser
  com.amazon.bueller.music            # Amazon Music
  com.amazon.systemnotices            # Amazon system notices
)

# Optional (WITH_RECS=1): the home screen app (com.amazon.tv.launcher) is connected to this,
# so turning it off may blank or break home rows. Apply it on its own, then run 'health'.
RECS_PACKAGES=(
  com.amazon.media.recommendations    # sponsored/recommended rows on the home screen
)

# Optional (WITH_OTA=1): stops Amazon updates from reverting this script.
# Trade-off: no more security fixes from Amazon.
OTA_PACKAGES=(
  com.amazon.device.software.ota
  com.amazon.device.software.ota.override
  com.amazon.tv.forcedotaupdater.v2
)

# Free ad-blocking DNS (Android private DNS over TLS). Checked by check-dns.sh.
DNS_HOST="dns.adguard-dns.com"

# Fire OS privacy settings: "namespace key apply-value factory-value".
# Fire OS uses its own amz_* keys; the plain Android limit_ad_tracking alone isn't enough.
SETTINGS=(
  "secure limit_ad_tracking 1 0"
  "secure amz_limit_ad_tracking 1 0"
  "secure non_amz_limit_ad_tracking 1 0"
  "secure USAGE_METRICS_UPLOAD_ENABLED 0 1"
  "secure usage_metrics_marketing_enabled 0 1"
  "secure pact_usage_collection_enabled 0 1"
)

adb_sh() { adb -s "$TV" shell "$@" </dev/null 2>&1 | tr -d '\r'; }

packages() {
  printf '%s\n' "${AD_PACKAGES[@]}" "${TRACKING_PACKAGES[@]}" "${UNUSED_PACKAGES[@]}"
  [[ "$WITH_RECS" == "1" ]] && printf '%s\n' "${RECS_PACKAGES[@]}"
  [[ "$WITH_OTA" == "1" ]] && printf '%s\n' "${OTA_PACKAGES[@]}"
  return 0
}

# Wake the TV, go Home, and check it still works: launcher running, network validated, DNS.
health() {
  local ok=1 launcher net dns
  adb_sh input keyevent KEYCODE_WAKEUP >/dev/null
  adb_sh input keyevent KEYCODE_HOME >/dev/null
  sleep 6
  launcher=$(adb_sh pidof com.amazon.tv.launcher)
  if [[ -n "$launcher" ]]; then echo "  ok    home screen app running"; else echo "  FAIL  home screen app not running"; ok=0; fi
  # Capture first: grep -q closing the pipe early would trip pipefail.
  local resumed; resumed=$(adb_sh dumpsys activity activities | grep -m1 "mResumedActivity")
  if [[ "$resumed" == *com.amazon.tv.launcher* ]]; then
    echo "  ok    home screen is showing"
  else
    echo "  WARN  home screen isn't the active screen (check the TV)"
  fi
  net=$(adb_sh dumpsys connectivity | grep -m1 -oE "NetworkAgentInfo\{.*VALIDATED" )
  if [[ -n "$net" ]]; then echo "  ok    internet connection validated"; else echo "  FAIL  internet not validated"; ok=0; fi
  dns=$(adb_sh settings get global private_dns_mode)
  echo "  info  private DNS mode: $dns $(adb_sh settings get global private_dns_specifier)"
  [[ $ok == 1 ]]
}

installed() { local l; l=$(adb_sh pm list packages "$1"); grep -qx "package:$1" <<<"$l"; }

disable_pkg() {
  local p="$1" out
  out=$(adb_sh pm disable-user --user 0 "$p")
  if grep -q "new state: disabled" <<<"$out"; then
    echo "  disabled        $p"; return
  fi
  # Fire OS blocks disabling some packages; removing them for the user is the fallback.
  # They stay on the system and come back with restore.
  out=$(adb_sh pm uninstall -k --user 0 "$p")
  if grep -q "Success" <<<"$out"; then
    echo "  removed (user)  $p"
  else
    echo "  BLOCKED         $p  ($out)"
  fi
}

restore_pkg() {
  local p="$1"
  adb_sh cmd package install-existing --user 0 "$p" >/dev/null
  adb_sh pm enable --user 0 "$p" >/dev/null
  echo "  restored        $p"
}

adb connect "$TV" >/dev/null 2>&1
if ! adb -s "$TV" get-state >/dev/null 2>&1; then
  echo "Can't reach the TV at $TV. Is it on, with ADB debugging enabled?"; exit 1
fi

case "$MODE" in
  preview)
    echo "Preview only. Nothing will change. Run './debloat.sh apply' to do it."
    echo; echo "Packages to disable:"
    while read -r p; do
      if installed "$p"; then echo "  will disable    $p"; else echo "  not installed   $p"; fi
    done < <(packages)
    echo; echo "Settings:"
    [[ "$WITH_DNS" == "1" ]] && echo "  private DNS     -> $DNS_HOST (ad blocking)"
    for s in "${SETTINGS[@]}"; do
      read -r ns key val _ <<<"$s"
      echo "  $key: $(adb_sh settings get "$ns" "$key") -> $val"
    done
    ;;
  apply)
    echo "Health before:"; health || { echo "TV isn't healthy before changes; stopping."; exit 1; }
    echo; echo "Disabling packages:"
    while read -r p; do installed "$p" && disable_pkg "$p"; done < <(packages)
    echo; echo "Settings:"
    if [[ "$WITH_DNS" == "1" ]]; then
      adb_sh settings put global private_dns_mode hostname
      adb_sh settings put global private_dns_specifier "$DNS_HOST"
      echo "  private DNS     -> $(adb_sh settings get global private_dns_specifier)"
    fi
    for s in "${SETTINGS[@]}"; do
      read -r ns key val _ <<<"$s"
      adb_sh settings put "$ns" "$key" "$val"
      echo "  $key -> $(adb_sh settings get "$ns" "$key")"
    done
    echo; echo "Health after:"
    health || echo "Something looks wrong. Run './debloat.sh restore' to undo everything."
    ;;
  restore)
    echo "Restoring packages:"
    WITH_OTA=1; WITH_RECS=1
    while read -r p; do restore_pkg "$p"; done < <(packages)
    adb_sh settings put global private_dns_mode opportunistic
    adb_sh settings delete global private_dns_specifier >/dev/null
    echo "  private DNS     -> opportunistic"
    for s in "${SETTINGS[@]}"; do
      read -r ns key _ orig <<<"$s"
      adb_sh settings put "$ns" "$key" "$orig"
      echo "  $key -> $orig"
    done
    ;;
  health)
    health
    ;;
  status)
    disabled=$(adb_sh pm list packages -d)
    WITH_OTA=1; WITH_RECS=1
    while read -r p; do
      if ! installed "$p"; then echo "  removed/absent  $p"
      elif grep -qx "package:$p" <<<"$disabled"; then echo "  disabled        $p"
      else echo "  enabled         $p"; fi
    done < <(packages)
    echo "  private DNS     -> $(adb_sh settings get global private_dns_mode) $(adb_sh settings get global private_dns_specifier)"
    ;;
  *) echo "Unknown mode: $MODE (use preview, apply, restore, status or health)"; exit 1 ;;
esac
