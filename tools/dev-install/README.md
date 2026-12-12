# Build and install the `.dev` app

`install.sh` builds OpenWispr as `com.voicerewriter.dev` and installs it on a phone over adb.

```sh
tools/dev-install/install.sh            # build, then install to the one attached device
tools/dev-install/install.sh -s DEVICE  # pick the device when several are attached
tools/dev-install/install.sh -n         # build only
```

## What you get

- **Release build type, signed with the Android debug key.** Not a Play Store build, and not the
  maintainer's key.
- **A separate app.** The `.dev` suffix lets it sit next to the official `com.voicerewriter` app. It can
  never replace or update that app (different package and key).
- **In-place updates.** The debug key is stable, so a newer build installs over the old one and keeps
  its models and history. Uninstalling the `.dev` app deletes them (the on-device model is about 0.9 GB).
- The suffix comes from a throwaway Gradle init script the script writes and deletes. Nothing in the
  repo's Gradle files changes. The script refuses to install anything that is not `com.voicerewriter.dev`.

## Prerequisites (once)

- JDK 17 (`brew install openjdk@17`), or set `JAVA_HOME`.
- Android SDK with platform 36, NDK 25.1.8937393 and 29, CMake 3.22.1 and 3.31.6. Point at it with
  `ANDROID_HOME` or `sdk.dir=` in `android/local.properties` (gitignored).
- The sherpa-onnx AAR in `android/app/libs/` (see `android/app/libs/REGENERATE.md`).
- `~/.android/debug.keystore`. Android creates it the first time you build a debug variant.
  If you ever lose it, a new one has a different key, and the phone will refuse to update; uninstall the
  `.dev` app once and reinstall.

## Phone over wireless debugging

1. Developer options -> Wireless debugging on. On first use, pair: `adb pair IP:PAIRPORT`, then enter the code.
2. `adb connect IP:PORT` (the port on the Wireless debugging screen changes when it is toggled).
3. `adb devices` should list it. The same phone can appear twice, once by IP and once by its
   `adb-...-._adb-tls-connect._tcp` name; pass either with `-s`.

If a second device is attached (a tablet, another phone) the script stops and asks for `-s`, so it can
never install to the wrong one by default.

## Each update

1. Optionally bump `versionCode` in `android/app/build.gradle.kts` so builds are easy to tell apart.
2. Run the script.
3. If HeliBoard (or another keyboard) cached the old keyboard list, switch keyboards once, or force-stop
   that keyboard app.
