# Proposal

## Why

The voice keyboard's bottom row starts with a globe key that switches to another keyboard. Android already shows its own keyboard-switch button in the navigation bar whenever a keyboard is up, so the globe key duplicates it. There is also no quick way to get from the keyboard to the OpenWispr app to change a setting or check a take. Tracked as CRA-211.

## What Changes

- Replace the globe (switch-keyboard) key in the keyboard's bottom row with a settings key, in the same position and size. Tapping it opens the OpenWispr app.
- Long-pressing the settings key opens Android's keyboard picker, so there is still a way to leave the keyboard from the keyboard itself on devices where the system switch button is hidden.
- The settings key works in every field, including password and incognito fields, like backspace and enter do now.
- The keyboard no longer switches straight to the previous keyboard from a key. Switching uses Android's navigation-bar button or the picker. The hand-off return to the previous keyboard after a voice-subtype take is unchanged.
- Update the "In use" line in the app's Voice keyboard settings row, which tells people to tap the globe key, and the user docs that list the keyboard's keys.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `keyboard-dictation`: the voice-only keyboard surface has a settings key in place of the switch-keyboard key, and the "no way to get stuck" scenario relies on the system switcher and a long-press picker. The password-field scenario lists the settings key in place of the switch key.

## Impact

- `android/app/src/main/java/com/voicerewriter/OpenWisprKeyboardService.kt`: bottom row of `Panel()`, `switchKeyboard()`, a new key action that starts the app's launch activity.
- `android/app/src/main/java/com/voicerewriter/SettingsActivity.kt`: Voice keyboard row text.
- `website/pseo/data/docs-text-insertion.json` and the pages generated from it (`website/docs/text-insertion.md`, `.html`).
- A new changelog file under `android/fastlane/metadata/android/en-US/changelogs/`.
- No new permissions or dependencies.
