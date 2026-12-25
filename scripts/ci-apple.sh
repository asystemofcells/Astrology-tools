#!/usr/bin/env bash
# Builds both iPhone and iPad apps with the widget and walks through them in simulators (run on a Mac with Xcode 16 or later).
#   scripts/ci-apple.sh "iPhone 16" "iPad Air 11-inch (M3)"
set -o pipefail
root="$(cd "$(dirname "$0")/.." && pwd)"; cd "$root/apps/ios"; export CI="${CI:-}"
command -v xcodegen >/dev/null || HOMEBREW_NO_AUTO_UPDATE=1 brew install --quiet xcodegen
export APP_VERSION="$(sed -n 's/^app.version=//p' "$root/gradle.properties")" APPLE_TEAM_ID="${APPLE_TEAM_ID:-}"; [ "$(uname -m)" = x86_64 ] && export OTHER_ARCH=arm64 || export OTHER_ARCH=x86_64; xcodegen --quiet || exit 1
say() { set -- "$1" "${2:-(it left no words)}"; [ -n "${GITHUB_ACTIONS:-}" ] && echo "::error title=$(printf '%s' "$1" | tr , ' ')::$(printf '%s' "$2" | tr -d '\r' | sed 's/%/%25/g' | awk 'NR > 1 { printf "%%0A" } { printf "%s", $0 }')"; echo "$1: $2"; }
# what a stopped app left behind: the reason, then where it was
crashes() { python3 - "$1" <<'PY'
import glob, json, os, sys
for f in sorted(glob.glob(os.path.expanduser("~/Library/Logs/DiagnosticReports/**/*.ips"), recursive=True), key=os.path.getmtime)[-3:]:
    if os.path.getmtime(f) < float(sys.argv[1]): continue
    try: d = json.loads(open(f, errors="replace").read().split("\n", 1)[1])
    except Exception as e: print(os.path.basename(f), "unreadable", e); continue
    images = d.get("usedImages", [])
    line = lambda x: (images[x["imageIndex"]].get("name", "?") if x.get("imageIndex", 99999) < len(images) else "?") + " " + str(x.get("symbol", hex(x.get("imageOffset", 0))))[:150]
    print("==", os.path.basename(f), json.dumps(d.get("exception", {})), json.dumps(d.get("termination", {}))[:200], json.dumps(d.get("asi", {}))[:900])
    back = d.get("lastExceptionBacktrace") or []; threads = d.get("threads", []); k = d.get("faultingThread", 0)
    for name, frames in (("exception", back), ("thread", threads[k].get("frames", []) if k < len(threads) else [])): 
        if frames: print(name + ":", *map(line, frames[:28]), sep="\n  ")
PY
}
up() { pgrep -f "/$1\.app/$1( |\$)" >/dev/null; }
x() { xcodebuild "$1" -project Shashwata.xcodeproj -scheme Panchang -configuration Debug -destination "id=$id" -derivedDataPath "$root/build/xcode" CODE_SIGN_IDENTITY=- "${@:2}"; }
code=0; n=0; began="$(date +%s)"
for device in "$@"; do n=$((n + 1)); log="$root/xcode-$n.log"; id="$(xcrun simctl list devices available | grep -F "$device (" | tail -1 | grep -oE '[0-9A-F-]{36}')"
  [ -n "$id" ] || { say "Simulator" "no '$device' here: $(xcrun simctl list devices available | grep -E 'iPhone|iPad' | cut -c1-60 | tr '\n' ';')"; code=1; continue; }
  x build-for-testing >"$log" 2>&1 || { code=1; say "$device, build" "$(grep -E '^e: |error:|ld: |BUILD FAILED|fatal' "$log" | awk '!s[$0]++' | head -50 | cut -c1-600)"; tail -60 "$log"; continue; }
  # code compiled against another version of a library than the one in the app: it builds, and stops where the missing part is called
  gone="$(grep -iE "no (function|constructor|property accessor|class) found for symbol|can not (be called|read|get instance)|unlinked" "$log" | grep -iE "shashwata|datetime|engine" | sort -u | head -20 | cut -c1-400)"; [ -n "$gone" ] && { code=1; say "$device, missing in a library" "$gone"; }
  # each app opens by itself and stays open; what it says on the way out is the reason when it does not
  xcrun simctl boot "$id" 2>/dev/null; xcrun simctl bootstatus "$id" -b >/dev/null
  for app in Panchang Workbench; do bid="app.shashwata.$(echo "$app" | tr '[:upper:]' '[:lower:]')"; out="$root/open-$n-$app.log"
    xcrun simctl install "$id" "$root/build/xcode/Build/Products/Debug-iphonesimulator/$app.app"
    xcrun simctl launch --console-pty --terminate-running-process "$id" "$bid" >"$out" 2>&1 & pid=$!
    # the first app on a simulator that has just started can take a minute to come up; the 25 seconds count from when it is there
    for _ in $(seq 1 180); do up "$app" || ! kill -0 "$pid" 2>/dev/null && break; sleep 1; done; sleep 25
    # an app in the simulator is a process of the Mac: that it is still there is what "stayed open" means
    if up "$app"; then echo "$device: $app opened and stayed open"; else code=1; sleep 5; say "$device, $app closed by itself" "$(tail -c 5000 "$out"; echo "-- the simulator lists:"; xcrun simctl spawn "$id" launchctl list 2>&1 | grep -iE "shashwata|error|fail" | head -5; echo "-- the Mac runs:"; pgrep -fl "$app" | cut -c1-300 | head -5; kill -0 "$pid" 2>/dev/null && echo "-- still being started" || echo "-- the start has ended")"; say "$device, $app crash report" "$(crashes "$began" | tail -c 9000)"; fi
    xcrun simctl terminate "$id" "$bid" 2>/dev/null; kill "$pid" 2>/dev/null; xcrun simctl uninstall "$id" "$bid"; done
  [ "$n" = 1 ] && echo "::notice title=Rights of the app::$(app="$root/build/xcode/Build/Products/Debug-iphonesimulator/Panchang.app"; { codesign -d --entitlements - --xml "$app" 2>/dev/null; otool -X -s __TEXT __entitlements "$app"/Panchang* 2>/dev/null | wc -c; ls "$app"; } | tr '\n' ' ' | cut -c1-1500)"
  tests="$(date +%s)"
  x test-without-building -resultBundlePath "$root/dist/$n.xcresult" >"$log" 2>&1 || { code=1
    say "$device" "$(grep -E 'error:|XCTAssert|Test Case .*(failed|passed)|fatal|\*\* ' "$log" | awk '!s[$0]++' | head -50 | cut -c1-900; echo "-- the end of the log"; grep -vE '^ *$|^    (t =|/)' "$log" | tail -12 | cut -c1-500)"; r="$(crashes "$tests" | tail -c 9000)"; [ -n "$r" ] && say "$device, crash report" "$r"; tail -60 "$log"; }
  ran="$(grep -E "Test Case.*(passed|failed)|Executed" "$log" | sort -u)"; echo "$ran"; echo "::notice title=$device ran::$(printf '%s' "$ran" | tr -d '\r' | tr '\n' ';' | cut -c1-1500)"
done
exit $code
