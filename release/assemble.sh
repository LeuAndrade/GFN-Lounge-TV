#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
apk=GFN_Lounge_TV_0.4.0.apk
tmp="$(mktemp)"
trap 'rm -f "$tmp"' EXIT
cat release/parts/part-?? > "$tmp"
printf '%s  %s\n' 'bede489fe7b588c8588e6cc467bb86203fda90a9c546c0d15fa33dd700fe3167' "$tmp" | sha256sum --check
mv "$tmp" "$apk"
echo "$apk"
