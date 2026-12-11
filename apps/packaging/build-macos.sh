#!/usr/bin/env bash
# macOS (run on a Mac): builds the .app, signs it, builds the .dmg, notarises and staples it.
#   MACOS_SIGN_IDENTITY="Developer ID Application: Name (TEAMID)" APPLE_ID=... APPLE_TEAM_ID=... APPLE_APP_PASSWORD=... apps/packaging/build-macos.sh panchang|workbench
# Without the signing variables it still builds an unsigned .dmg for local testing, and says so. Accounts and certificates: docs/release.md.
set -euo pipefail
app="${1:?panchang or workbench}"; root="$(cd "$(dirname "$0")/../.." && pwd)"; cd "$root"
[ "$(uname)" = Darwin ] || { echo "Run this on a Mac." >&2; exit 1; }
args=(":apps:$app:packageDmg")
if [ -n "${MACOS_SIGN_IDENTITY:-}" ]; then args+=(-Pcompose.desktop.mac.sign=true -Pcompose.desktop.mac.signing.identity="$MACOS_SIGN_IDENTITY"); else echo "UNSIGNED build: MACOS_SIGN_IDENTITY is not set."; fi
./gradlew "${args[@]}"
dmg="$(ls apps/$app/build/compose/binaries/main/dmg/*.dmg | head -1)"
if [ -n "${MACOS_SIGN_IDENTITY:-}" ] && [ -n "${APPLE_ID:-}" ]; then
  xcrun notarytool submit "$dmg" --apple-id "$APPLE_ID" --team-id "$APPLE_TEAM_ID" --password "$APPLE_APP_PASSWORD" --wait && xcrun stapler staple "$dmg"
else echo "NOT notarised: APPLE_ID / APPLE_TEAM_ID / APPLE_APP_PASSWORD not set."; fi
echo "$dmg"
