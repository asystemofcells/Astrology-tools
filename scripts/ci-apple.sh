#!/usr/bin/env bash
# Builds both iPhone and iPad apps with the widget and walks through them in simulators (run on a Mac with Xcode 16 or later).
#   scripts/ci-apple.sh "iPhone 16" "iPad Air 11-inch (M3)"
set -uo pipefail
root="$(cd "$(dirname "$0")/.." && pwd)"; cd "$root/apps/ios"; export CI="${CI:-}"
command -v xcodegen >/dev/null || HOMEBREW_NO_AUTO_UPDATE=1 brew install --quiet xcodegen
export APP_VERSION="$(sed -n 's/^app.version=//p' "$root/gradle.properties")" APPLE_TEAM_ID="${APPLE_TEAM_ID:-}"; [ "$(uname -m)" = x86_64 ] && export OTHER_ARCH=arm64 || export OTHER_ARCH=x86_64; xcodegen --quiet || exit 1
say() { [ -n "${GITHUB_ACTIONS:-}" ] && echo "::error title=$1::$(printf '%s' "$2" | sed 's/%/%25/g' | sed -e ':a' -e 'N' -e '$!ba' -e 's/\n/%0A/g')"; echo "$1: $2"; }
code=0; n=0
for device in "$@"; do n=$((n + 1)); log="$root/xcode-$n.log"; id="$(xcrun simctl list devices available | grep -F "$device (" | tail -1 | grep -oE '[0-9A-F-]{36}')"
  [ -n "$id" ] || { say "Simulator" "no '$device' here: $(xcrun simctl list devices available | grep -E 'iPhone|iPad' | cut -c1-60 | tr '\n' ';')"; code=1; continue; }
  xcodebuild test -project Shashwata.xcodeproj -scheme Panchang -configuration Debug -destination "id=$id" -derivedDataPath "$root/build/xcode" -resultBundlePath "$root/dist/$n.xcresult" CODE_SIGN_IDENTITY=- >"$log" 2>&1 || { code=1
    say "$device" "$(grep -E '^e: |error:|XCTAssert|Test Case .*(failed|passed)|ld: |BUILD FAILED|fatal|\*\* ' "$log" | awk '!s[$0]++' | head -50 | cut -c1-600)"; tail -60 "$log"; }
  grep -E "Test Case.*(passed|failed)|Executed" "$log" | sort -u
done
exit $code
