#!/usr/bin/env bash
# Build OpenWispr as a side-by-side "dev" app (com.voicerewriter.dev) and install it on a phone.
#
# It is the release build type, signed with the standard Android debug key, with ".dev" added to
# the application id. That keeps it next to the official app (it can never replace or update it),
# and because the signing key is stable, a newer build installs over the old one as an update,
# keeping models and history.
#
# Usage: tools/dev-install/install.sh [-s DEVICE] [-n]
#   -s DEVICE  adb device to install to (see `adb devices`). Required when more than one is attached.
#   -n         build only, do not install.
#
# Bump `versionCode` in android/app/build.gradle.kts for a build you want to tell apart.
set -euo pipefail

repo="$(cd "$(dirname "$0")/../.." && pwd)"
android="$repo/android"
device=""
install=1
while getopts "s:n" opt; do
  case "$opt" in
    s) device="$OPTARG" ;;
    n) install=0 ;;
    *) sed -n '2,13p' "$0"; exit 2 ;;
  esac
done

die() { echo "error: $*" >&2; exit 1; }

# --- toolchain -----------------------------------------------------------------------------
if [ -z "${JAVA_HOME:-}" ]; then
  for j in /opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home \
           /usr/local/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home; do
    [ -x "$j/bin/java" ] && JAVA_HOME="$j" && break
  done
fi
[ -n "${JAVA_HOME:-}" ] || die "JDK 17 not found. Install it (brew install openjdk@17) or set JAVA_HOME."
export JAVA_HOME PATH="$JAVA_HOME/bin:$PATH"

sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [ -z "$sdk" ] && [ -f "$android/local.properties" ]; then
  sdk="$(sed -n 's/^sdk\.dir=//p' "$android/local.properties" | head -1)"
fi
[ -d "$sdk" ] || die "Android SDK not found. Set ANDROID_HOME or add sdk.dir=... to android/local.properties."
export PATH="$PATH:$sdk/platform-tools"

ls "$android"/app/libs/*.aar >/dev/null 2>&1 \
  || die "the sherpa-onnx AAR is missing from android/app/libs (see android/app/libs/REGENERATE.md)."

keystore="$HOME/.android/debug.keystore"
[ -f "$keystore" ] || die "$keystore not found. Build any debug variant once so Android creates it."

# --- build ---------------------------------------------------------------------------------
init="$(mktemp -t openwispr-dev-suffix).gradle"
trap 'rm -f "$init"' EXIT
cat > "$init" <<'GRADLE'
allprojects {
    afterEvaluate { p ->
        if (p.plugins.hasPlugin('com.android.application')) {
            p.android.defaultConfig.applicationIdSuffix = '.dev'
        }
    }
}
GRADLE

# These are the public defaults of the Android debug keystore, not secrets.
export OPENWISPR_KEYSTORE_FILE="$keystore" OPENWISPR_KEYSTORE_PASSWORD=android \
       OPENWISPR_KEY_ALIAS=androiddebugkey OPENWISPR_KEY_PASSWORD=android

echo "==> Building release (debug-signed, .dev)"
(cd "$android" && ./gradlew -I "$init" :app:assembleRelease -q)

apk="$android/app/build/outputs/apk/release/app-release.apk"
[ -f "$apk" ] || die "build produced no APK at $apk"

# Never install anything that is not the .dev id: the real id would try to replace the official app.
aapt="$(ls -d "$sdk"/build-tools/*/aapt 2>/dev/null | sort -V | tail -1)"
[ -x "$aapt" ] || die "aapt not found under $sdk/build-tools."
badging="$("$aapt" dump badging "$apk" | sed -n "s/^package: name='\([^']*\)' versionCode='\([^']*\)' versionName='\([^']*\)'.*/\1 \2 \3/p" | head -1)"
read -r pkg code name <<<"$badging"
[ "$pkg" = "com.voicerewriter.dev" ] || die "built package is '$pkg', expected com.voicerewriter.dev. Not installing."
echo "==> Built $pkg  versionCode=$code  versionName=$name"
echo "    $apk"

[ "$install" = 1 ] || exit 0

# --- install -------------------------------------------------------------------------------
if [ -z "$device" ]; then
  devices="$(adb devices | awk 'NR>1 && $2=="device" {print $1}')"
  count="$(printf '%s\n' "$devices" | grep -c . || true)"
  if [ "$count" = 0 ]; then die "no adb device. Turn on Wireless debugging and run: adb pair / adb connect"; fi
  if [ "$count" -gt 1 ]; then
    echo "More than one device is attached; pick one with -s:" >&2
    printf '  %s\n' $devices >&2
    exit 2
  fi
  device="$devices"
fi

echo "==> Installing to $device"
adb -s "$device" install -r "$apk"
echo "==> Done. com.voicerewriter.dev $name ($code) is on the phone."
