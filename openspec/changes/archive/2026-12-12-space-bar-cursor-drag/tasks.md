## 1. Cursor step maths

- [x] 1.1 Add a pure function that converts accumulated horizontal drag px and a step size px into whole signed cursor steps and the remaining drag, with unit tests (below one step, exactly one, several steps, negative direction, direction reversal keeping the remainder, zero step size)

## 2. Space bar gesture

- [x] 2.1 Rework `SpaceBar` in `OpenWisprKeyboardService.kt` to a `pointerInput` gesture: lift before `HOLD_MS` commits a space; staying down past `HOLD_MS` enters cursor mode with a haptic tick
- [x] 2.2 In cursor mode, feed horizontal drag into the step function and send `KEYCODE_DPAD_LEFT` or `KEYCODE_DPAD_RIGHT` once per step through `sendDownUpKeyEvents`; commit no space on lift
- [x] 2.3 Verify on a device in a normal field, a multi-line field and a password field: tap inserts a space, hold and slide moves the cursor both ways, lifting after cursor mode inserts nothing, and a dictation lands at the moved cursor

## 3. Docs

- [x] 3.1 Mention hold-and-slide on the space bar in the keyboard section of the user docs (`website/pseo/data`) and rebuild the pages with `node website/pseo/build.mjs`, reverting `website/sitemap.xml`
- [x] 3.2 Add a line to the next changelog file, keeping it under 500 characters, and bump `versionCode` if a release is cut

## 4. Verification

- [x] 4.1 Run the unit tests and `openspec validate space-bar-cursor-drag --strict`
