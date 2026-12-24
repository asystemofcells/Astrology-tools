#!/usr/bin/env bash
# Linux: builds a self-contained app image, packs it as a .tar.gz, and builds a .deb when dpkg-deb and fakeroot are there.
#   apps/packaging/build-linux.sh panchang|workbench
# Output: dist/  with a .sha256 beside each file. Linux packages are not signed; the checksum is what a person can verify.
set -euo pipefail
app="${1:?panchang or workbench}"; root="$(cd "$(dirname "$0")/../.." && pwd)"; cd "$root"
case "$app" in panchang) name=ShashwataPanchang;; workbench) name=ShashwataWorkbench;; *) echo "unknown app $app" >&2; exit 1;; esac
scripts/ci-gradle.sh ":apps:$app:createDistributable"
image="apps/$app/build/compose/binaries/main/app/$name"; mkdir -p dist; version="$(sed -n 's/.*packageVersion = "\([^"]*\)".*/\1/p' "apps/$app/build.gradle.kts")"
tar -C "$(dirname "$image")" -czf "dist/$name-$version-linux-x64.tar.gz" "$name"
if command -v dpkg-deb >/dev/null && command -v fakeroot >/dev/null; then ./gradlew ":apps:$app:packageDeb"; cp "apps/$app/build/compose/binaries/main/deb/"*.deb "dist/$name-$version-linux-x64.deb"
else echo "skip .deb: dpkg-deb and fakeroot are needed"; fi
(cd dist && for f in "$name-$version"-linux-x64.*; do case "$f" in *.sha256) ;; *) sha256sum "$f" > "$f.sha256";; esac; done; ls -l "$name"*)
