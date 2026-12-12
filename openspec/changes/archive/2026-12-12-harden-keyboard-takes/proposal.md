# Proposal

## Why

A review of the voice keyboard found two gaps in how it handles a take.

- **Incognito takes stay on disk.** Dictating into an incognito field skips the history entry, but the take's write-ahead audio is still settled and kept. When "Keep history" is on, the recording and its final text stay on the phone and can be retried from Home. The spec promises that incognito takes are not kept.
- **Two quick taps can start two takes.** The keyboard loads settings before it starts recording. A second tap during that wait finds the keyboard still idle and starts another take, which can open the microphone twice.

## What Changes

- Incognito fields still dictate and insert text exactly as they do today. When an incognito take ends, its saved audio and text are deleted, whether it was delivered, cancelled, failed, or cut off because the keyboard closed. An incognito take that fails is therefore not retryable from Home; the user dictates again.
- Whether a take is incognito is decided when it starts. Moving to another field mid-take does not change it.
- The keyboard runs one take at a time. Mic taps while a take is starting are ignored, and the dictation pipeline refuses to start a recording while one is already running.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `keyboard-dictation`: incognito takes leave no audio or text behind, a failed take is retryable only when it is not incognito, and the keyboard runs one take at a time.

## Impact

- `OpenWisprKeyboardService.kt`: a take-start guard, the incognito flag captured per take, and incognito clean-up on delivery, failure, cancel and teardown.
- `DictationController.kt`: a way to delete the current take's audio without changing the on-screen stage, and `start()` does nothing while already recording. The bubble does not call `start()`, so its behaviour is unchanged.
- `KeyboardField.kt` and unit tests for the new decisions.
- The privacy page and docs describe incognito dictation; their wording is checked and corrected if needed.
