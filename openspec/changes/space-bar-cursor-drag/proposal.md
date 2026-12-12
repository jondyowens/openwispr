# Proposal

## Why

The voice keyboard has no typing layout, so after a dictation the only way to fix a word or insert text mid-sentence is to tap into the field to reposition the cursor, which often pops the selection handles or moves the caret to the wrong spot. Gboard and most keyboards let you hold the space bar and slide to move the cursor; a voice-only keyboard needs it even more.

## What Changes

- Holding the space bar for a moment enters a cursor mode, and sliding left or right then moves the cursor one character per fixed step of horizontal travel.
- A quick tap on the space bar still inserts a space, as today. Entering cursor mode on a hold means no space is inserted when the finger lifts.
- A short haptic tick marks the moment cursor mode starts, so the user knows the slide is live.
- The cursor moves with the field's own left and right key events, so the keyboard reads none of the field's text.
- Dictation is unaffected: a take still lands at the cursor where it is when the take completes.

## Capabilities

### New Capabilities

### Modified Capabilities
- `keyboard-dictation`: the voice-only keyboard surface requirement gains hold-and-slide cursor movement on the space bar.

## Impact

- `OpenWisprKeyboardService.kt`: the `SpaceBar` composable gets a hold-then-drag gesture and a haptic tick, and the service sends DPAD left or right key events.
- `KeyboardField.kt` or a small new pure helper: converts accumulated drag distance into whole cursor steps, so it can be unit-tested.
- Tests for the step conversion; a manual device check in a text field.
- User docs (keyboard section) and the changelog mention the gesture.
- No new permissions, no settings, no change to the bubble or the Accessibility service.
