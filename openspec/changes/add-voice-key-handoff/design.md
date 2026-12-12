## Context

Verified on the user's phone with HeliBoard: with a `voice` subtype declared, HeliBoard shows its toolbar mic and tapping it switches to the OpenWispr keyboard. Before the subtype was declared there was no mic. The platform behind this is `InputMethodManager.getShortcutInputMethodsAndSubtypes()`, which HeliBoard calls. It walks the enabled keyboards, system ones first, and returns the first one that has a `voice` subtype. It checks only as many subtype slots as the keyboard has enabled subtypes, so with the voice subtype in the second slot and one enabled subtype, it was never seen until the order was swapped.

## Goals / Non-Goals

**Goals:** HeliBoard's mic key starts OpenWispr dictation in one tap and brings the user back to HeliBoard. A normal selection of the keyboard is unchanged.

**Non-Goals:** choosing which keyboard owns the mic key (the platform returns one), supporting keyboards that use a different voice protocol, a setting to turn the hand-off off, and changes to the bubble.

## Decisions

1. **Subtypes.** `method.xml` declares the `voice` subtype first (`isAuxiliary`, locale `en_US`) and a normal `keyboard` subtype second. Voice must be first because of the slot-count behavior above. It must NOT set `overridesImplicitlyEnabledSubtype`: that makes the voice subtype the default whenever the keyboard is selected normally, which a device test showed turns every normal selection into a hand-off.
2. **Detect arrival.** In `onStartInputView`, read `currentInputMethodSubtype?.mode`. If it is `voice` and the arrival has not been handled, mark the arrival handled and begin a take as a tap-to-toggle take. "Handled once per arrival" is a flag cleared in `onFinishInputView(finishingInput = true)` so a later rotation or re-focus does not start again.
3. **Normal selection after a hand-off.** The platform may remember the voice subtype as OpenWispr's current one, so a later normal selection would look like a hand-off. After consuming an arrival, switch OpenWispr's own subtype back to the `keyboard` subtype with `switchInputMethod(ownId, keyboardSubtype)` on API 28 and up. This is the one thing to verify first on the device: select OpenWispr from the switcher after a hand-off and confirm it does not auto-start.
4. **Return.** Remember that the current take came from a hand-off. When it is delivered, cancelled, or errors, call `switchToPreviousInputMethod()`, which already exists in `switchKeyboard`. On API below 28 there is no previous-keyboard call, so the keyboard stays, which is acceptable and matches the existing switch key.
5. **Guards.** No auto-start in a sensitive field, and none when the microphone is not granted: the existing mic-permission message and trampoline run instead, and the keyboard stays so the user can finish granting. Pure helpers in `KeyboardField` decide "auto-start now" and "return after take" so they are unit-testable.
6. **Recording style.** The hand-off take is tap-to-toggle, not hold-to-talk, since there is no finger on the mic button. The existing stop button and recording indicator apply.

## Risks / Trade-offs

- **One voice keyboard wins.** The platform returns the first voice keyboard it finds, system ones first. If Google voice typing is enabled, HeliBoard's mic goes to it, not OpenWispr. Documented, not fixable from our side.
- **Subtype memory.** If the system keeps the voice subtype current, decision 3 is required or normal selections will start recording. Verified on a device before relying on it.
- **Auto-return surprise.** Returning to the previous keyboard after each take assumes the user wants it. Chosen to match Gboard's voice typing, and called out as an assumption below.
- **Entering through a different keyboard's mic.** Other keyboards that use the same subtype mechanism get the same behavior for free; not tested.

## Open Questions

- Should returning to the previous keyboard be optional? Assumed always for hand-off takes; a setting is out of scope for now.
