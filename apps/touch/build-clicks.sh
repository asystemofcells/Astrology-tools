#!/usr/bin/env bash
# Makes the four .click files from dist/touch (written by package.py) with Clickable, Ubuntu Touch's own build tool (needs Docker and Python).
# Install on the phone:  clickable install --ssh <phone>   or open the file on the phone with UT Tweak Tool or OpenStore.
set -uo pipefail
root="$(cd "$(dirname "$0")/../.." && pwd)"; python3 -m pip install --quiet --user clickable-ut==8.10.0 2>/dev/null || python3 -m pip install --quiet --user --break-system-packages clickable-ut==8.10.0; export PATH="$HOME/.local/bin:$PATH"
command -v docker >/dev/null && export CLICKABLE_DOCKER_COMMAND=docker      # rootless podman cannot unpack the 24.04 image
mkdir -p "$root/dist/touch-out"; bad=0
for d in "$root"/dist/touch/*-*; do [ -f "$d/manifest.json" ] || continue; n="$(basename "$d")"; cd "$d"
  if ! out="$(clickable build --arch all --skip-review --non-interactive 2>&1)"; then echo "$out" | tail -20; echo "::error title=$n::$(echo "$out" | tail -8 | tr '\n' ' ' | cut -c1-900)"; bad=1; continue; fi
  f="$(find . -name '*.click' | head -1)"; [ -n "$f" ] || { echo "::error title=$n::no .click file was made"; bad=1; continue; }
  review="$(clickable review --arch all --non-interactive 2>&1)" || { echo "$review"; echo "::error title=$n review::$(echo "$review" | grep -iE 'error|fail|not ' | head -12 | tr '\n' ' ' | cut -c1-1200)"; bad=1; }
  cp "$f" "$root/dist/touch-out/$n-$(sed -n 's/^app.version=//p' "$root/gradle.properties").click"
done
cp -r "$root/dist/touch-pictures" "$root/dist/touch-out/pictures" 2>/dev/null; ls -l "$root/dist/touch-out"; exit $bad
