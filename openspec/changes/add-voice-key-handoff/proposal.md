# Proposal

## Why

Users who keep a full keyboard such as HeliBoard want its mic key to run OpenWispr, so dictating is one tap away without switching keyboards by hand. Tried on a device: once OpenWispr declares a `voice` input method subtype, HeliBoard shows its mic key and tapping it switches to the OpenWispr keyboard. But that lands on a keyboard that is waiting for a second tap on its own mic button, and leaves the user there instead of back in their typing keyboard.

## What Changes

- Declare a `voice` input method subtype (placed first, ahead of the normal keyboard subtype) so keyboards that offer a voice shortcut, HeliBoard among them, find OpenWispr.
- When OpenWispr is entered through that voice subtype, start recording at once, as if the mic had been tapped, unless the field is a password field or the microphone is not allowed.
- When that take finishes, is cancelled, or fails, switch back to the keyboard the user came from, so the flow is: mic key, speak, tap to stop, text appears, typing keyboard is back.
- Selecting OpenWispr normally from the keyboard switcher behaves as today: no auto-start and no auto-return.

## Capabilities

### New Capabilities

### Modified Capabilities
- `keyboard-dictation`: adds a requirement for hand-off from another keyboard's voice key.

## Impact

- `android/app/src/main/res/xml/method.xml`: the two subtypes.
- `OpenWisprKeyboardService.kt`: detect entry through the voice subtype once per arrival, auto-start the take, and return to the previous keyboard when it ends.
- `KeyboardField.kt`: small pure decisions for auto-start and return, unit-tested.
- User docs and the changelog describe how to turn the mic key on in HeliBoard.
- No new permissions. The bubble, Accessibility service and settings are untouched.
