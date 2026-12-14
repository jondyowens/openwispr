# Tasks

## 1. Settings key

- [x] 1.1 Give `SideKey` in `OpenWisprKeyboardService.kt` an optional `onLongClick` (via `combinedClickable`), keeping existing callers unchanged; verify the module compiles with `./gradlew :app:compileDebugKotlin`
- [x] 1.2 Add `openApp()`, which starts `packageManager.getLaunchIntentForPackage(packageName)` with `FLAG_ACTIVITY_NEW_TASK`, and `showKeyboardPicker()`, which calls `showInputMethodPicker()`; remove `switchKeyboard()` and the `Icons.Default.Language` import; verify with `grep -n "switchKeyboard\|Language" OpenWisprKeyboardService.kt` returning nothing
- [x] 1.3 Replace the globe key in `Panel()` with `SideKey(Icons.Default.Settings, "Open OpenWispr", onLongClick = ::showKeyboardPicker) { openApp() }`; verify the unit tests still pass with `./gradlew :app:testDebugUnitTest`

## 2. App text and docs

- [x] 2.1 Change the `kbSelected` line of the Voice keyboard row in `SettingsActivity.kt` from the globe key to Android's keyboard button (for example "In use. Use the keyboard button at the bottom of the screen to go back to your usual keyboard."); verify by reading the row on the device
- [x] 2.2 In `website/pseo/data/docs-text-insertion.json`, list the keys as "a settings key, a space bar, and backspace and enter keys", say the settings key opens OpenWispr and holding it shows the keyboard picker; rebuild with `node website/pseo/build.mjs`, revert `website/sitemap.xml`, and verify `grep -rn "switch-keyboard" website/docs website/pseo/data` returns nothing
- [x] 2.3 Add `android/fastlane/metadata/android/en-US/changelogs/18.txt` (under 500 characters) describing the settings key, and bump `versionCode` to 18 in `android/app/build.gradle.kts` if a release is cut

## 3. Verification

- [x] 3.1 Install the `.dev` build with `tools/dev-install/install.sh` and check on the Pixel: tapping the settings key opens OpenWispr (bringing an open task forward), holding it shows the keyboard picker, the nav-bar keyboard button still switches keyboards, the key works in a password field, and tapping it mid-recording ends the take as hiding the keyboard does
- [x] 3.2 Run `openspec validate remove-keyboard-globe-key --strict` and verify it passes
