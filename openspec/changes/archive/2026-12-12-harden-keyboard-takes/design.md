# Design

## Context

See proposal.md for why. Relevant current behaviour:

- `DictationController.stop()` writes each take to `PendingAudio` before transcribing it (write-ahead), because the cloud engine uploads a file and a failure should not lose the recording.
- On success, the keyboard's `deliver()` calls `controller.settle(take, text)`. `PendingAudio.settle` writes the final text into the record and keeps the audio when Keep history is on. On failure, the record is released and stays retryable from Home.
- `incognito` is a service field, overwritten by every `onStartInput`, so it describes the current field rather than the field the take started in.
- `beginTake()` launches a coroutine that suspends on `settingsRepo.settings.first()` before `controller.start()`. Until that resumes, the stage is still `IDLE`/`ERROR`/`REVIEW`, so `onMicDown` calls `beginTake()` again. `start()` has no stage check.
- Only the keyboard calls `controller.start()`; the bubble has its own path.

## Goals / Non-Goals

**Goals:**
- Incognito takes leave no `PendingAudio` record after they end, however they end.
- At most one `beginTake` → `start` sequence is in flight at a time.

**Non-Goals:**
- Skipping the write-ahead file for incognito takes. The cloud path needs it, and keeping one code path is simpler.
- The quick-release case from the review (letting go before the settings load turns a short hold into a tap-started take). That is a separate change.
- Any change to bubble behaviour.

## Decisions

**1. Capture `incognito` per take.** `beginTake()` stores `takeIncognito = incognito` next to `takeSettings`, and every clean-up decision reads `takeIncognito`. *Alternative:* read `incognito` at delivery. Rejected, because a take can end after the keyboard has attached to a different field.

**2. Delete instead of settle at the end of an incognito take.** Add `DictationController.discardPending()`. It discards the current `pendingId` through `PendingAudio.discard` on a background thread, clears `pendingId`, and leaves `stage` and `error` alone. The keyboard calls it:
- in `deliver()`, in place of `settle()`, when `takeIncognito` is set;
- when the stage becomes `ERROR` and the take is incognito, so the error message stays visible but nothing is left to retry;
- in `cancelTake()` (already `discardAudio = true`, unchanged);
- in `onDestroy()`, which uses `controller.cancel(discardAudio = takeIncognito)` instead of `cancel()`.

*Alternative:* call `controller.cancel(discardAudio = true)`. Rejected, because `cancel()` sets the stage to `IDLE` and the ERROR handler needs the error to stay on screen.

The decision "settle or discard" goes in a small pure function, `KeyboardField.keepsAudio(incognito)`, so it can be unit-tested with the other field rules.

**3. A start guard in the service.** A `starting` flag is set in `beginTake()` before the coroutine launches and cleared in a `finally` once `controller.start()` returns. `onMicDown` ignores presses while `starting` is set. The rule goes in `KeyboardField.canBeginTake(stage, starting)` for testing. *Alternative:* disable the mic button in the UI while starting. Rejected, because the hand-off auto-start also calls `beginTake()` and does not go through the button.

**4. Defensive guard in the controller.** `start()` returns early while the stage is `RECORDING`. `WAITING_MODEL` is still allowed, because that path re-enters `start()` on purpose. This protects any future caller from opening the recorder twice.

## Risks / Trade-offs

- [An incognito take that fails cannot be retried] → This is intended: retrying needs the audio kept. The keyboard's error message stays, and the user dictates again.
- [If the process dies mid-take, the incognito write-ahead file survives] → The next `start()` purges it only when Keep history is off. This is accepted for now; it requires a crash during a take, and the file holds no field content.
- [`discardPending()` racing with transcription still running] → It is only called once a take has ended (delivered, `ERROR`, cancelled or destroyed), and `PendingAudio.discard` also clears the in-flight claim.

## Migration Plan

No data migration is needed. Takes already settled from incognito fields before this change stay until the user deletes them or turns history off.
