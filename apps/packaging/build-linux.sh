#!/usr/bin/env bash
# Linux: builds a self-contained app image, a .deb, and (if appimagetool is installed) an .AppImage.
#   apps/packaging/build-linux.sh panchang|workbench
# Output: apps/<app>/build/compose/binaries/main/{app,deb}/  and  apps/<app>/build/<Name>-x86_64.AppImage
set -euo pipefail
app="${1:?panchang or workbench}"; root="$(cd "$(dirname "$0")/../.." && pwd)"; cd "$root"
case "$app" in panchang) name=ShashwataPanchang;; workbench) name=ShashwataWorkbench;; *) echo "unknown app $app" >&2; exit 1;; esac
./gradlew ":apps:$app:createDistributable"
image="apps/$app/build/compose/binaries/main/app/$name"
if command -v dpkg-deb >/dev/null && command -v fakeroot >/dev/null; then ./gradlew ":apps:$app:packageDeb"; else echo "skip .deb: dpkg-deb and fakeroot are needed"; fi
if command -v appimagetool >/dev/null; then
  appdir="apps/$app/build/$name.AppDir"; rm -rf "$appdir"; mkdir -p "$appdir/usr"; cp -r "$image"/* "$appdir/usr/"
  cat > "$appdir/AppRun" <<R
#!/bin/sh
HERE="\$(dirname "\$(readlink -f "\$0")")"; exec "\$HERE/usr/bin/$name" "\$@"
R
  chmod +x "$appdir/AppRun"
  printf '[Desktop Entry]\nType=Application\nName=%s\nExec=%s\nIcon=%s\nCategories=Utility;\n' "$name" "$name" "$name" > "$appdir/$name.desktop"
  [ -f "$appdir/usr/lib/$name.png" ] && cp "$appdir/usr/lib/$name.png" "$appdir/$name.png" || : > "$appdir/$name.png"
  ARCH=x86_64 appimagetool "$appdir" "apps/$app/build/$name-x86_64.AppImage"
else echo "skip .AppImage: install appimagetool (https://github.com/AppImage/appimagetool). The app image above runs as it is."; fi
