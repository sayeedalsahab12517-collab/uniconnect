#!/usr/bin/env bash
# Generates PNG favicons from assets/img/favicon.svg using rsvg-convert.
set -euo pipefail
IMG="$(cd "$(dirname "$0")/.." && pwd)/src/main/resources/public/assets/img"
command -v rsvg-convert >/dev/null || { echo "rsvg-convert not found" >&2; exit 1; }
rsvg-convert -w 48  -h 48  "$IMG/favicon.svg" -o "$IMG/favicon.png"
rsvg-convert -w 192 -h 192 "$IMG/favicon.svg" -o "$IMG/favicon-192.png"
rsvg-convert -w 512 -h 512 "$IMG/favicon.svg" -o "$IMG/favicon-512.png"
echo "Generated favicon.png, favicon-192.png, favicon-512.png in $IMG"
