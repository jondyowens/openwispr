# Design

## Context

- Dictation today is driven from `RewriteActivity` (a translucent Activity with the pipeline inlined in a composable). Delivery goes `acceptVoice` → `OpenWisprAccessibilityService.enqueueInsert`, or the clipboard.
- `DictationController` already holds that pipeline without UI and emits a `Take` for the caller to deliver. Its header says an IME is the intended client and that nothing calls it yet. It requires mic permission to be granted already, and takes a `CoroutineScope`.
- An IME must not start an Activity to do its work: that would take window focus and drop the `InputConnection`. So the keyboard cannot reuse `RewriteActivity`.
- Existing spec coverage: none (`openspec/specs` is empty), so `keyboard-dictation` is the first capability.
- Observed assumption: the request's "accessibility button" means the floating bubble that depends on the Accessibility service. The keyboard is added beside it.

## Goals / Non-Goals

**Goals:**
- A voice-only keyboard: big mic button (tap or hold), no special permissions beyond the mic.
- Reuse `DictationController` unchanged in behavior, so bubble and keyboard output match.

**Non-Goals:**
- Rewiring `RewriteActivity` onto `DictationController` (the planned A2 step). It stays a separate change so the keyboard does not carry that regression risk.
- Any letter/symbol typing layout, swipe typing, suggestions, emoji, themes. Users switch to their normal keyboard to type.
- The text-rewrite/"polish selection" flow inside the keyboard.

## Decisions

1. **`InputMethodService` with a Compose panel.** The app UI is Compose; use `ComposeView` in `onCreateInputView`, with the lifecycle/saved-state owners an IME has to supply itself (a service is not a `LifecycleOwner`). Alternative: classic `KeyboardView`/XML. Rejected: deprecated, and a second UI toolkit to maintain.

2. **Dictate in-process, commit via `currentInputConnection`.** `DictationController(context, serviceScope)` with `onTake` calling `commitText(text, 1)` on whatever connection is attached when the take completes (the field the user is now in), and the clipboard only when there is none. This matches the spec; a pure `KeyboardField.deliveryTarget` holds the rule so it is unit-tested. Alternative: hand off to the accessibility service. Rejected: that is the dependency we are removing. Alternative: reject takes whose field changed. Rejected: the user is looking at the new field, and losing words is worse than landing them where they are typing.

3. **Mic permission handoff via a small trampoline Activity** that requests RECORD_AUDIO and finishes. Alternative: send the user to onboarding. Rejected as heavier than needed. The onboarding flow also gets a keyboard step.

4. **Hold-to-talk and tap-to-toggle both supported**, using the controller's `holdToTalk` flag, matching the bubble. The keyboard defaults to tap-to-toggle.

5. **Lifecycle:** `onFinishInputView`/`onWindowHidden` while recording → `controller.stop(settings)` so the take is saved and transcribed (audio is written ahead by `PendingAudio`), and delivered only if still attached, otherwise left retryable in Home history. Never keep the mic open without a visible keyboard.

6. **Sensitive and incognito fields:** read `EditorInfo.inputType` (password variations) and disable the mic there. `IME_FLAG_NO_PERSONALIZED_LEARNING` marks incognito or private fields (DuckDuckGo, Firefox Focus); those are dictated into normally but the take is not saved to history. Field content is never logged or stored.

7. **No typing layout.** The panel is the mic button plus a thin row: switch-keyboard, backspace (repeat via a coroutine ticker), enter (`performEditorAction` with the field's action, else a newline). Backspace and enter are kept so a dictation can be fixed or sent without switching away; they are cheap to drop if unwanted. Alternative: mic only. Rejected because a keyboard with no way to delete or send is frustrating.

8. **Setup state** via `InputMethodManager.enabledInputMethodList` (enabled) and `Settings.Secure.DEFAULT_INPUT_METHOD` (selected), added next to the existing checks in `SetupUtils`. Deep links: `ACTION_INPUT_METHOD_SETTINGS`, and `InputMethodManager.showInputMethodPicker()` for switching (only from a foreground UI).

9. **No double insert:** when the keyboard handles a take, it does not call `OpenWisprAccessibilityService.enqueueInsert`. The bubble's own tap opens `RewriteActivity`, which is a different path, so the two do not share a take. While the keyboard is the visible input, the bubble stays as-is (it is already gated on keyboard visibility).

10. **Smart leading space.** Before committing a take, read one character with `getTextBeforeCursor(1, 0)` and prefix a space when it is a non-space, non-opening character and the text does not start with punctuation. The rule is a pure `KeyboardField.leadingSpace`, unit-tested. This is the only read of field content; it is a single character, never stored or logged, and skipped when there is no connection. It means the privacy copy says "at most one character before the cursor" rather than "never reads the field". Alternative: always prefix a space. Rejected: it adds a stray space at the start of a field or after a newline. Alternative: track our own last insert. Rejected: it goes stale when the user types or moves the cursor.
11. **A real space bar.** A weighted key between the switch key and backspace/enter, committing a space. Alternative: none (voice-only). Rejected after review: dictating, fixing and continuing needs a way to separate words.
12. **Dictation settings are shared** (engine, language, polish, vocab). No new settings except an optional "keyboard layout" later.

## Risks / Trade-offs

- [Compose inside a service is fiddly (lifecycle owners, window insets)] → Build the lifecycle shim first and verify on a device before the UI work.
- [Users must switch keyboards to type, which Android makes slightly clunky] → Make the switch key prominent; setup copy explains the keyboard is for dictation and keeps the normal keyboard one tap away.
- [Play policy: keyboards get extra scrutiny and privacy disclosures] → Update privacy text and data-safety answers in the same release; the keyboard reads no field content.
- [Background mic risk] → Lifecycle rule in decision 5, with a test.
- [Samsung/OEM keyboards may hide third-party IMEs behind extra steps] → Setup screen explains both screens; troubleshooting doc entry.
- [`DictationController` has had no real caller and no tests yet] → Add the characterisation tests (its own A1) before relying on it.

## Migration Plan

Additive. Ship in a normal release behind no flag: the keyboard is inert until the user enables it in system settings. Rollback is removing the manifest service in a patch release. No data migration.

## Open Questions

- Whether to offer a one-tap "dictate" long-press on the space bar. Can be decided during UI work without changing specs.
