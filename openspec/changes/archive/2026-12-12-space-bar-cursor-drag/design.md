## Context

The space bar is a `SpaceBar` composable in `OpenWisprKeyboardService.kt` built on `Modifier.clickable`, which commits `" "` on tap. The keyboard has no layout and reads at most one character before the cursor (for the smart leading space); that privacy rule is in the keyboard-dictation spec and should not widen.

## Goals / Non-Goals

**Goals:** hold-then-slide cursor movement that works in every editor, without reading field text. A quick tap keeps inserting a space.

**Non-Goals:** text selection while sliding, word-level or line-level jumps, a speed-scaled slide, vertical movement, or a setting to turn the gesture off.

## Decisions

1. **Hold, then slide.** Cursor mode starts when a press is still down after `HOLD_MS` (about 200 ms), not on movement alone. A hold-less swipe therefore does nothing, and a slightly sloppy tap cannot start it. The hold delay is shorter than the mic's 450 ms, since the two controls never conflict.
2. **Move with key events, not selection.** Send `KEYCODE_DPAD_LEFT` and `KEYCODE_DPAD_RIGHT` through `sendDownUpKeyEvents`, the same way backspace already sends `KEYCODE_DEL`. Moving by `InputConnection.setSelection` would need the current selection offsets, which means reading the field's text through `getExtractedText`; DPAD events need no reads, which keeps the privacy rule intact. Cursor movement crosses line breaks naturally.
3. **Pure step conversion.** A small pure function turns accumulated horizontal drag (in px) and a step size (in px) into whole signed steps plus the remainder. The step size is about 14 dp converted to px at the call site. That makes the maths unit-testable on the JVM, as `KeyboardField` already is.
4. **No space after cursor mode.** The space is committed on release only if cursor mode never started. This avoids stray spaces after a reposition, and is the behavior the spec states.
5. **Haptic tick.** `HapticFeedbackType.LongPress` when cursor mode starts, so a user whose finger covers the bar knows the slide is live. No sound, no visual change beyond the pressed state.
6. **Gesture implementation.** Replace `clickable` with a `pointerInput` using `awaitEachGesture`: wait for down, wait for up or for `HOLD_MS` to elapse via `withTimeoutOrNull`, and either commit the space (up first) or enter cursor mode and loop over horizontal drag events until up. The `SpaceBar` takes `onTap`, `onStart` and `onSteps(Int)` callbacks, the service supplies them, and the composable stays free of `InputConnection` calls.
7. **Dictation interplay.** Nothing special. A take commits at the cursor when it completes, so moving the cursor while recording moves where the text lands, which is what the user would expect.

## Risks / Trade-offs

- A few editors (some WebViews and custom fields) ignore DPAD events → the cursor does not move there. Accepted for now; mention in the manual check.
- A user who holds the bar a little long meaning to type a space gets none. The delay is long enough that a normal tap never reaches it.
- Sliding without a hold does nothing, which is less discoverable than Gboard, but matches the request for tap-and-hold.

## Open Questions

- Step size (14 dp) and hold delay (200 ms, tuned down from 300 ms on a device) are starting values to tune on the device.
