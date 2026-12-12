# Tasks

## 1. One take at a time

- [x] 1.1 Add `KeyboardField.canBeginTake(stage, starting)` (false while starting, or while recording, transcribing, correcting or waiting for the model). Verify with new `KeyboardFieldTest` cases covering each stage with `starting` true and false.
- [x] 1.2 In `OpenWisprKeyboardService`, set a `starting` flag in `beginTake()` before launching, clear it in a `finally` after `controller.start()`, and check `canBeginTake` in `onMicDown` and in the hand-off auto-start. Verify by reading the code: every `beginTake` caller goes through the guard.
- [x] 1.3 Make `DictationController.start()` return early while the stage is `RECORDING`, leaving `WAITING_MODEL` re-entry alone. Verify `./gradlew :app:testDebugUnitTest` passes, including the existing `DictationControllerTest` cases.

## 2. Incognito takes leave nothing behind

- [x] 2.1 Add `DictationController.discardPending()`: it discards the current pending audio and clears `pendingId` without changing `stage` or `error`. Verify with `DictationControllerTest` cases: `discardPending()` leaves a `REVIEW` stage as it is, and leaves an `ERROR` stage with its message.
- [x] 2.2 Add `KeyboardField.keepsAudio(incognito)` and test it in `KeyboardFieldTest`.
- [x] 2.3 In the service, capture `takeIncognito` in `beginTake()`. Use it in `deliver()` (skip history and `discardPending()` instead of `settle()` when incognito), in the `ERROR` collector (`discardPending()` when incognito), and in `onDestroy()` (`cancel(discardAudio = takeIncognito)`). Verify by reading the code: no path reads the live `incognito` field after the take has started.
- [x] 2.4 Check the privacy page (`website/privacy.md`) and the troubleshooting docs, then the matching `.html` and `pseo/data` JSON, against the new behaviour: incognito takes are not kept and failed incognito takes cannot be retried. Update any wording that says otherwise. Verify with a grep for "incognito" across `website/`.

## 3. On-device check

- [x] 3.1 Build and install the debug build on the Pixel. In a Chrome incognito tab, check that dictation inserts text and leaves no new entry on Home with Keep history on. Tap the mic twice quickly and check that a single take runs.

## Workflow follow-up

- Sync the delta into `openspec/specs/keyboard-dictation/spec.md` and archive the change once it has been verified.
