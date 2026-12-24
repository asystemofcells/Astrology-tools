#!/usr/bin/env bash
# Runs the Android app on an emulator (CI, Linux with KVM): the instrumented tests on the debug build, then the shrunk release build, signed
# with a throwaway debug key, started from a fresh install and walked through once.
#   scripts/ci-emulator.sh 36
set -euo pipefail
api="${1:?Android API level}"; root="$(cd "$(dirname "$0")/.." && pwd)"; sdk="${ANDROID_HOME:?}"; pkg=app.shashwata.panchang.free
export PATH="$sdk/platform-tools:$sdk/emulator:$sdk/cmdline-tools/latest/bin:$PATH"
[ -w /dev/kvm ] || { echo 'KERNEL=="kvm", GROUP="kvm", MODE="0666", OPTIONS+="static_node=kvm"' | sudo tee /etc/udev/rules.d/99-kvm4all.rules >/dev/null; sudo udevadm control --reload-rules; sudo udevadm trigger --name-match=kvm; sleep 2; }
image="system-images;android-$api;google_apis;x86_64"
{ yes || true; } | sdkmanager --install "$image" emulator platform-tools >/dev/null
# avdmanager and the emulator disagree about the default folder on newer images, so name it
export ANDROID_AVD_HOME="$HOME/.android/avd"; mkdir -p "$ANDROID_AVD_HOME"
echo no | avdmanager create avd --force -n ci -k "$image" -d pixel_5 >/dev/null
emulator -avd ci -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader_indirect -memory 3072 >"$root/emulator.log" 2>&1 & emu=$!
trap 'adb emu kill >/dev/null 2>&1 || true' EXIT
booted=; for _ in $(seq 150); do
  kill -0 $emu 2>/dev/null || { echo "::error::the emulator stopped"; tail -40 "$root/emulator.log"; exit 1; }
  if [ "$(timeout 10 adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ]; then booted=1; break; fi; sleep 3; done
[ -n "$booted" ] || { echo "::error::the emulator did not finish starting"; tail -40 "$root/emulator.log"; exit 1; }
for s in window_animation_scale transition_animation_scale animator_duration_scale; do adb shell settings put global $s 0; done
adb shell input keyevent 82 || true
cd "$root/apps/android"; shots="$root/apps/android/screens-$api"; mkdir -p "$shots"
"$root/scripts/ci-gradle.sh" -C apps/android --continue :app:connectedDebugAndroidTest :workbench:connectedDebugAndroidTest || { why="$(find . -path '*androidTest-results*' -name '*.xml' -exec grep -hA6 '<failure' {} + | cut -c1-500 | head -60)"; echo "$why"; echo "::error title=Tests on Android $api::$(printf '%s' "$why" | sed 's/%/%25/g' | sed ':a;N;$!ba;s/\n/%0A/g')"; adb logcat -d -s AndroidRuntime:E TestRunner:E | tail -60; exit 1; }
find . -path '*additional_output*' -name 'widget-*.png' -exec cp {} "$shots/" \;
python3 - <<'P'
import glob, xml.etree.ElementTree as E
n = [t.get("name") for f in glob.glob("*/build/outputs/androidTest-results/connected/**/*.xml", recursive=True) for t in E.parse(f).iter("testcase")]; print(len(n), "instrumented tests passed:", ", ".join(sorted(n))); assert len(n) >= 15
P

# ---- the build that would go to Play, shrunk by R8 ----
"$root/gradlew" --no-daemon :app:assembleRelease :workbench:assembleRelease
bt="$(ls -d "$sdk"/build-tools/* | sort -V | tail -1)"; apk="$root/release-smoke.apk"; ks="$root/smoke.keystore"
rm -f "$ks"; keytool -genkeypair -keystore "$ks" -storepass android -keypass android -alias a -keyalg RSA -keysize 2048 -validity 1 -dname CN=smoke >/dev/null 2>&1
"$bt/zipalign" -f 4 app/build/outputs/apk/release/app-release-unsigned.apk "$apk"; "$bt/apksigner" sign --ks "$ks" --ks-pass pass:android "$apk"
echo "Release APK: $(stat -c %s "$apk") bytes. Permissions:"; "$bt/aapt2" dump permissions "$apk"; "$bt/aapt2" dump badging "$apk" | grep -E '^package|targetSdk|sdkVersion|application-label:'
if "$bt/aapt2" dump permissions "$apk" | grep -q 'android.permission.INTERNET'; then echo "::error::the release build asks for the internet"; exit 1; fi
adb uninstall $pkg >/dev/null 2>&1 || true; adb install "$apk"; adb logcat -c || true;      # Android 8 refuses to clear some logs; the tests before this passed, so no crash is hidden
# older images end `svc` with an error although it worked, so ask the network itself
adb shell svc wifi disable || true; adb shell svc data disable || true; sleep 3
if adb shell ping -c 1 -W 2 8.8.8.8 >/dev/null 2>&1; then net="network still on"; else net="network off"; fi; echo "$net"
screen() { adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 || true; adb exec-out cat /sdcard/ui.xml; }
# the keyboard of the Android 8 image sometimes crashes by itself and its notice covers the app
see() { for _ in $(seq 60); do x="$(screen)"; if printf '%s' "$x" | grep -qF "$1"; then return 0; fi; if printf '%s' "$x" | grep -q 'text="Gboard '; then echo "the image's own keyboard stopped; closing its notice"; adb shell input keyevent 4; fi; sleep 1; done; echo "::error::never saw '$1' on Android $api, only: $(screen | grep -oE 'text="[^"]+"' | head -25 | tr '\n' ' ')"; adb logcat -d -s AndroidRuntime:E | tail -40; exit 1; }
tap() { see "$1"; b="$(screen | python3 -c '
import re, sys
t = sys.argv[1]; x = sys.stdin.read()
for m in re.finditer(r"<node [^>]*>", x):
    if "text=\"%s\"" % t in m[0]: a = list(map(int, re.search(r"bounds=\"\[(\d+),(\d+)\]\[(\d+),(\d+)\]\"", m[0]).groups())); print((a[0]+a[2])//2, (a[1]+a[3])//2); break' "$1")"; adb shell input tap $b; }
shot() { adb exec-out screencap -p > "$shots/$1.png"; }
# Play refuses screenshots more than twice as long as they are wide, so the pictures are taken at 1080 x 1920
adb shell wm size 1080x1920; adb shell wm density 420
adb shell am start -W -n $pkg/app.shashwata.android.MainActivity
see "Your city"; shot 1-setup; tap "Indore"; tap "Begin"; see "Tithi now"; shot 2-today; screen | grep -oE 'text="[^"]+"' | head -40
tap "Dates"; see "Festivals"; shot 3-dates; tap "Calendar"; see "The small number"; shot 4-calendar; tap "Family"; see "Add a family member"; shot 4b-family; tap "Guide"; see "Finds what the guide"; shot 5-guide; tap "More"; see "Birth star"; tap "Settings"; see "Lunar months"; shot 6-settings
adb shell cmd uimode night yes || true; sleep 3; adb shell input keyevent 4; tap "Today"; see "Tithi now"; shot 7-today-dark
adb shell cmd uimode night no || true; adb shell wm size 1600x2560; adb shell wm density 320; sleep 4; see "Tithi now"; shot 8-tablet; tap "Guide"; see "Finds what the guide"; shot 9-tablet-guide; adb shell wm size reset; adb shell wm density reset; sleep 2
adb shell pidof $pkg >/dev/null || { echo "::error::the release build stopped running"; adb logcat -d -s AndroidRuntime:E | tail -40; exit 1; }
if adb logcat -d -s AndroidRuntime:E | grep -q "Process: $pkg"; then echo "::error::the release build crashed"; adb logcat -d -s AndroidRuntime:E | tail -40; exit 1; fi
# ---- the Workbench, the same way ----
wb=app.shashwata.workbench; wapk="$root/workbench-smoke.apk"; "$bt/zipalign" -f 4 workbench/build/outputs/apk/release/workbench-release-unsigned.apk "$wapk"; "$bt/apksigner" sign --ks "$ks" --ks-pass pass:android "$wapk"
echo "Workbench release APK: $(stat -c %s "$wapk") bytes"; "$bt/aapt2" dump badging "$wapk" | grep -E '^package|targetSdk|sdkVersion|application-label:'
if "$bt/aapt2" dump permissions "$wapk" | grep -q "name='android.permission"; then echo "::error::the Workbench asks for a permission"; exit 1; fi
adb uninstall $wb >/dev/null 2>&1 || true; adb install "$wapk"; adb shell wm size 1080x1920; adb shell wm density 420; adb shell am start -W -n $wb/app.shashwata.workbench.android.MainActivity; see "Password again"; shot wb-1-first
adb shell pidof $wb >/dev/null || { echo "::error::the Workbench stopped running"; adb logcat -d -s AndroidRuntime:E | tail -40; exit 1; }; adb shell wm size reset; adb shell wm density reset
echo "Release build: fresh install, $net, every tab, dark mode and a tablet screen on API $api, no crash."
