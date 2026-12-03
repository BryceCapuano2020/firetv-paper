#!/usr/bin/env bash
# Checks AdGuard DNS (the ad-blocking DNS debloat.sh sets with WITH_DNS=1) from this Mac:
# ad servers should be blocked, streaming and Fire TV services should still resolve.
# Read-only: sends DNS lookups for public domain names only.

set -uo pipefail
ADGUARD_IP="94.140.14.14"   # AdGuard DNS default (ad-blocking) resolver

SHOULD_BLOCK=(
  aax.amazon-adsystem.com
  mads.amazon-adsystem.com
  s.amazon-adsystem.com
  device-metrics-us.amazon.com
  doubleclick.net
  googleads.g.doubleclick.net
)

MUST_WORK=(
  # Fire TV itself (sign-in, home screen, Appstore, connectivity check)
  api.amazon.com
  firetvcaptiveportal.com
  amazon.com
  images-na.ssl-images-amazon.com
  m.media-amazon.com
  # Prime Video
  atv-ps.amazon.com
  # Netflix
  www.netflix.com
  api-global.netflix.com
  # Disney+
  disney.api.edge.bamgrid.com
  # Apple TV / AirPlay
  tv.apple.com
  play.itunes.apple.com
  # Spotify
  apresolve.spotify.com
  # YouTube
  www.youtube.com
  youtubei.googleapis.com
  i.ytimg.com
  # Formula 1
  f1tv.formula1.com
)

blocked() {  # AdGuard answers blocked names with 0.0.0.0 or nothing
  local a; a=$(dig +short +time=3 +tries=1 @"$ADGUARD_IP" "$1" A | grep -E '^[0-9.]+$' | head -1)
  [[ -z "$a" || "$a" == "0.0.0.0" ]]
}

fail=0
echo "Should be blocked:"
for d in "${SHOULD_BLOCK[@]}"; do
  if blocked "$d"; then echo "  ok       blocked  $d"; else echo "  WARN     allowed  $d"; fi
done
echo; echo "Must still work:"
for d in "${MUST_WORK[@]}"; do
  if blocked "$d"; then echo "  FAIL     blocked  $d"; fail=1; else echo "  ok       resolves $d"; fi
done
echo
if nc -z -G3 dns.adguard-dns.com 853 2>/dev/null; then
  echo "DNS-over-TLS (port 853) to dns.adguard-dns.com reachable from this network: ok"
else
  echo "FAIL: can't reach dns.adguard-dns.com:853. The TV would fall back to or lose DNS."; fail=1
fi
exit $fail
