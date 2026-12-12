## 1. Subtypes

- [x] 1.1 Keep `res/xml/method.xml` with the `voice` subtype first and the `keyboard` subtype second, with a comment explaining why the order matters (already trialled on a device; commit it)
- [x] 1.2 Verify on the device that `ime list` shows the voice subtype and HeliBoard's toolbar mic switches to OpenWispr

## 2. Hand-off behavior

- [x] 2.1 Add pure helpers to `KeyboardField` for "auto-start on arrival" (voice subtype, not sensitive, not already handled) and "return after take" (the take came from a hand-off), with unit tests
- [x] 2.2 In `OpenWisprKeyboardService`, detect arrival through the voice subtype in `onStartInputView`, handle it once per arrival, and begin a tap-to-toggle take
- [x] 2.3 After consuming an arrival, switch OpenWispr's own subtype back to the keyboard subtype (API 28 and up) so a later normal selection does not auto-start
- [x] 2.4 When a hand-off take is delivered, cancelled, or fails, call `switchToPreviousInputMethod()`; keep the keyboard when the microphone is not allowed or the field is sensitive

## 3. Device checks

- [x] 3.1 With HeliBoard: tap its mic, speak, tap to stop; the text appears and HeliBoard returns. Also cancel a take and confirm the return
- [x] 3.2 Pick OpenWispr from the switcher after a hand-off; confirm it shows the idle mic and does not auto-start
- [x] 3.3 Rotate the screen during a hand-off take; confirm no second take starts, and test a password field and a denied microphone (rotation and password field verified on a device; denied microphone not device-tested, it reuses the existing mic-permission path)

## 4. Docs and verification

- [x] 4.1 Mention the HeliBoard mic key in the keyboard docs (`website/pseo/data`), including that an enabled Google voice typing takes the key first; rebuild with `node website/pseo/build.mjs` and revert `website/sitemap.xml`
- [x] 4.2 Add a line to the next changelog file under 500 characters and bump `versionCode`
- [x] 4.3 Run the unit tests and `openspec validate add-voice-key-handoff --strict`
