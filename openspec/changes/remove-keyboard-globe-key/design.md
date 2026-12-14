# Design

## Context

The bottom row of the keyboard panel (`Panel()` in `OpenWisprKeyboardService.kt`) is: globe `SideKey` → `switchKeyboard()`, space bar, backspace `HoldKey`, enter `SideKey`. `switchKeyboard()` calls `switchToPreviousInputMethod()` on API 28+ and falls back to `showInputMethodPicker()`. The keyboard is an `InputMethodService`, so it can start an Activity only as a new task. `HomeActivity` is the launcher activity. `onFinishInputView` already stops a recording when the keyboard goes away, and delivers to the clipboard if the field is detached.

## Goals / Non-Goals

**Goals:**
- One key in the globe's slot that opens the app, with a long-press escape hatch to the keyboard picker.

**Non-Goals:**
- Opening a particular screen (Settings, the Voice keyboard section). The key opens the app as the launcher would.
- Changing the voice-subtype hand-off return, which still uses `switchToPreviousInputMethod()`.
- Hiding or disabling the key during a take.

## Decisions

- **Open the app with the launch intent.** Use `packageManager.getLaunchIntentForPackage(packageName)` with `FLAG_ACTIVITY_NEW_TASK`. That brings an existing OpenWispr task forward instead of stacking a second Home, and it picks up the `.dev` suffix build without hard-coding a class. Alternative: an explicit `Intent(this, SettingsActivity::class.java)`. Rejected because `SettingsActivity` is not exported, would open in a fresh task without Home behind it, and the issue asks for the app, not a screen.
- **Icon and label.** `Icons.Default.Settings` with content description "Open OpenWispr". The settings gear says "go to the app's controls" without suggesting it changes keyboard settings.
- **Long-press shows the picker.** Add an `onLongClick` to the settings key that calls `InputMethodManager.showInputMethodPicker()`. Android hides the navigation-bar switcher on some setups (for example gesture navigation with the "show keyboard switch button" option off on some OEMs), and a keyboard with no letters must never strand the user. A long-press costs no screen space. Alternative: drop the switch entirely and trust the system button. Rejected because of the stranding risk. `SideKey` gains an optional `onLongClick` and uses `combinedClickable` for it.
- **A take in flight is left to the existing lifecycle.** Starting the app hides the keyboard, so `onFinishInputView` stops the recording and the take is delivered or kept, as the spec already requires for switching apps. No new code path.
- **Remove `switchKeyboard()`.** It has no other caller once the globe key is gone. The picker call moves into the long-press handler.

## Risks / Trade-offs

- [Users who relied on the globe key to jump straight back to their last keyboard now need the nav-bar button or two taps through the picker] → The nav-bar button does the same jump on Pixel and most devices. The Settings row text and docs say where switching lives now.
- [Long-press is hidden behaviour] → It is a fallback, not the main path. The docs mention it once.
- [Starting an activity from an IME can be blocked by background-activity-start rules] → An IME that is showing is a visible window responding to a user tap, which Android allows. Verify on the Pixel.

## Migration Plan

Ships in the next app build. No data or settings migrate. Roll back by reverting the commit.
