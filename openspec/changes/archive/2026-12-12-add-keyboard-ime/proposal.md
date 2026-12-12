# Proposal

## Why

Today Android dictation only works through the floating bubble, which needs two special grants (draw-over-apps and an Accessibility service) and a foreground service. Many people won't grant Accessibility, and some apps hide their fields from it (#69, #70, #78), so the text falls back to the clipboard. A keyboard (an Input Method Editor) is the platform's native way to put text into any field. It needs neither grant, and it gets a real `InputConnection` to the focused field. It also gives a place to dictate that is always where the user is typing.

## What Changes

- Add an OpenWispr keyboard (`InputMethodService`) that the user can enable and switch to in Android settings. Its core is a dictation panel: a mic button that records, transcribes, and commits the text into the focused field with `commitText`.
- The keyboard runs the existing dictation pipeline (mic, STT, vocab, cleanup, LLM polish) through `DictationController`, which was built for this and has no caller yet. Dictation behaves the same as the bubble's, apart from where the text goes.
- The keyboard is voice-only, not a typing keyboard: it replaces the keyboard area with a large mic button (tap to toggle, or hold to talk), plus a small row with a switch-keyboard key, backspace and enter. There is no letter layout. Users switch to their normal keyboard to type.
- Add a setup step (onboarding and Settings) that shows whether the keyboard is enabled and selected, and deep-links to the right system screens.
- The floating bubble and Accessibility auto-insert stay as they are, and the user can use either or both. Nothing is removed or made to depend on the keyboard.
- Where mic permission is missing, the keyboard hands off to the app to ask, since a service can't show a runtime permission prompt.

## Capabilities

### New Capabilities
- `keyboard-dictation`: a voice-only OpenWispr input method that records speech and commits the processed text into the focused field, with setup/status in the app and dictation behavior consistent with the bubble.

### Modified Capabilities
<!-- None. The repo has no existing specs; bubble and accessibility behavior are unchanged. -->

## Impact

- New code in `android/app/src/main/java/com/voicerewriter/`: an `InputMethodService` subclass, keyboard UI, and a thin adapter around `DictationController`.
- `AndroidManifest.xml`: new `BIND_INPUT_METHOD` service with `res/xml/method.xml`. No new permissions (RECORD_AUDIO is already declared).
- `DictationController` gets its first caller; `RewriteActivity` is not rewired in this change.
- `OnboardingActivity`, `HomeActivity`/`SettingsActivity`, and `SetupUtils` get a keyboard setup row. Strings for the IME label and settings.
- Privacy copy (`website/privacy.md`, `website/docs/*`, Play listing text) must say that the keyboard has no network access of its own and sees only the text field it is attached to, and that audio handling matches the bubble's. Play data-safety wording should be rechecked.
- Release: new versionCode and changelog under `android/fastlane/metadata/android/en-US/changelogs/`.
