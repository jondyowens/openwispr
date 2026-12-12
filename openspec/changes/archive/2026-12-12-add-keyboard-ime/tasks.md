# Tasks

## 1. Make DictationController safe to depend on

- [x] 1.1 Add JVM characterisation tests for `DictationController` pipeline decisions (`clean`, `skipPolish`, `dropChatTerminalPeriod`, stage transitions on mic-denied) in `android/app/src/test/java/com/voicerewriter/`; verify with `./gradlew :app:testDebugUnitTest`
- [x] 1.2 Confirm `DictationController` runs from a service-owned `CoroutineScope` with no Activity assumption (audit `AudioRecorder`, `PendingAudio`, `appLabel`); verify by a device/instrumented run that starts and stops a take outside any Activity

## 2. Keyboard service skeleton

- [x] 2.1 Add `res/xml/method.xml`, the `BIND_INPUT_METHOD` service entry in `AndroidManifest.xml`, and the IME label strings; verify the keyboard appears in Android's keyboard list on a device/emulator
- [x] 2.2 Implement `OpenWisprKeyboardService : InputMethodService` with a `ComposeView` and the lifecycle/saved-state owner shim; verify an empty panel shows and survives a rotation without crashing
- [x] 2.3 Put the delivery rule (commit to the attached field, clipboard when none) in a pure `KeyboardField.deliveryTarget`; verify with a unit test

## 3. Dictation panel

- [x] 3.1 Add the mic control and state display (idle, recording, transcribing, error) bound to `DictationController.stage`/`amps`; verify the states render in a Compose preview and on a device
- [x] 3.2 Wire `onTake` to `commitText` on the attached connection, with clipboard fallback and a notice when no connection; verify a spoken take lands at the cursor in a notes app and replaces a selection
- [x] 3.3 Support tap-to-toggle and hold-to-talk on the mic button, plus stop and cancel; verify holding records only while held, and cancel inserts nothing
- [x] 3.4 Stop recording when the keyboard hides or the app switches (`onFinishInputView`/`onWindowHidden`), keeping the take recoverable; verify by hiding the keyboard mid-recording and checking the mic indicator clears and the take is in Home history or delivered
- [x] 3.5 Disable the mic for password fields (incognito fields dictate without history); verify with a unit test over `EditorInfo.inputType` values and a manual check in a password field
- [x] 3.6 Handle missing RECORD_AUDIO with a trampoline permission Activity and return to ready on grant; verify on a fresh install with the permission revoked
- [x] 3.7 Ensure the keyboard path never calls `OpenWisprAccessibilityService.enqueueInsert`; verify with the bubble and keyboard both on that one dictation inserts once

## 4. Keyboard surface

- [x] 4.1 Build the panel layout: large mic button, switch-keyboard key, backspace with repeat, and enter that performs the field's `imeAction`; verify in a notes app that backspace deletes (repeating while held) and Search/Send actions fire
- [x] 4.2 Add the switch-keyboard key (`switchToPreviousInputMethod` with picker fallback); verify it leaves to the previous keyboard and is visible in every state, including errors
- [x] 4.3 Add a space bar between the switch key and backspace/enter; verify on a device that pressing it inserts a space at the cursor
- [x] 4.4 Add a smart leading space to dictated text via a pure `KeyboardField.leadingSpace` with unit tests (empty, after letter, after space, newline, opening bracket or quote, text starting with punctuation); verify on a device that two dictations in a row are separated by a space

## 5. Setup and status in the app

- [x] 5.1 Add `SetupUtils.keyboardEnabled`/`keyboardSelected` (via `InputMethodManager` and `DEFAULT_INPUT_METHOD`) and the deep-link intents; verify with a unit/instrumented test on enabled and selected states
- [x] 5.2 Add a keyboard row to Settings and a keyboard step to onboarding, refreshed on resume like the other special-access rows; verify enable → select flow end to end on a device
- [x] 5.3 Document the keyboard in `website/docs/` (setup, switching, troubleshooting for OEM keyboards) and update `website/privacy.md`; verify the pages build/render and the privacy text matches the behavior in the spec

## 6. Release

- [x] 6.1 Update the Play listing text (`android/fastlane/metadata/android/en-US/full_description.txt`) and add the next changelog file (`14.txt`); verify the changelog is under the store's 500-character limit
- [x] 6.2 Integration pass on a physical device: keyboard-only (no Accessibility, no overlay), bubble-only, and both together; verify each spec scenario in `specs/keyboard-dictation/spec.md`

## Workflow follow-up

- Bump `versionCode` to 14 at release time, matching `changelogs/14.txt`.
- In Play Console, re-review the data-safety answers and the permissions declaration for an app that now ships a keyboard, before the release that includes it.
