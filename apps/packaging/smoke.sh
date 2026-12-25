#!/usr/bin/env bash
# Starts the packaged app (not the Gradle one) with an empty home folder and checks that it stays up and writes nothing to its error log.
#   apps/packaging/smoke.sh panchang|workbench      (Linux needs a display: run under xvfb-run)
set -euo pipefail
app="${1:?panchang or workbench}"; root="$(cd "$(dirname "$0")/../.." && pwd)"; case "$app" in panchang) name=ShashwataPanchang;; workbench) name=ShashwataWorkbench;; esac
dir="$root/apps/$app/build/compose/binaries/main/app"
case "$(uname -s)" in Darwin) exe="$dir/$name.app/Contents/MacOS/$name";; Linux) exe="$dir/$name/bin/$name";; *) exe="$dir/$name/$name.exe";; esac
[ -e "$exe" ] || { echo "::error::no packaged app at $exe"; exit 1; }
home="$(mktemp -d)"; log="$home/out.log"
[ "$(uname -s)" = Linux ] && export SKIKO_RENDER_API=SOFTWARE      # a virtual display has no graphics card
# first: the calculations, the content and (Workbench) a PDF, inside the package and without a window. Windows apps have no console, so there only the exit code counts.
if ! out="$(JAVA_TOOL_OPTIONS= "$exe" --self-test 2>&1)"; then echo "::error::$name --self-test failed: $(echo "$out" | head -5 | tr '\n' ' ')"; exit 1; fi
echo "$out"; case "$(uname -s)" in Darwin|Linux) echo "$out" | grep -q "SELF-TEST OK" || { echo "::error::$name --self-test said nothing"; exit 1; };; esac
# the runtime inside the package reads the home folder from the user account, so point it at the empty one
JAVA_TOOL_OPTIONS="-Duser.home=$(cygpath -w "$home" 2>/dev/null || echo "$home")" "$exe" >"$log" 2>&1 & pid=$!
sleep 25; if ! kill -0 $pid 2>/dev/null; then echo "::error::$name stopped by itself"; cat "$log"; exit 1; fi
kill $pid 2>/dev/null || true; sleep 1; cat "$log"
if grep -E 'Exception|Error' "$log"; then echo "::error::$name wrote an error"; exit 1; fi
echo "$name started from its package with an empty home folder and was still running after 25 seconds."
