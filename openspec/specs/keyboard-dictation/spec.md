# keyboard-dictation Specification

## Purpose

OpenWispr as a voice-only system keyboard: a mic button that dictates into the focused field without the Accessibility service or overlay, alongside the bubble. It defines how the keyboard is enabled and selected, how it dictates, what it does in password and incognito fields, and how it shares settings and privacy rules with the bubble.

## Requirements

### Requirement: OpenWispr is selectable as a system keyboard
The app SHALL register an input method that appears in Android's keyboard list, can be enabled in system settings, and can be chosen as the active keyboard, without requiring the Accessibility service or the overlay permission.

#### Scenario: Enabling the keyboard
- **WHEN** the user turns on OpenWispr in Android's on-screen keyboard settings
- **THEN** OpenWispr appears in the keyboard switcher and can be selected

#### Scenario: No special grants needed
- **WHEN** Accessibility and draw-over-apps are both off
- **THEN** the keyboard still opens, records, and inserts text

### Requirement: Dictate into the focused field
The keyboard SHALL provide a mic control that records speech, runs it through the same dictation pipeline as the bubble, and commits the resulting text at the cursor of the attached field through the input connection, replacing any selection.

#### Scenario: Tap to dictate
- **WHEN** the user taps the mic with a field focused, speaks, and stops
- **THEN** the processed text is inserted at the cursor and the keyboard returns to idle

#### Scenario: Same processing as the bubble
- **WHEN** the same speech is dictated through the keyboard and through the bubble with the same settings
- **THEN** both produce the same processed text

#### Scenario: Text goes to the attached field
- **WHEN** the user switches to another field before the transcription finishes
- **THEN** the text is committed to the field the keyboard is attached to when the take completes, never to a field that has since lost focus, and never to the clipboard unless no field is attached

#### Scenario: Back-to-back dictations
- **WHEN** a dictation is inserted right after existing text that ends in a non-space character
- **THEN** a single space is added before it, so the words do not run together

#### Scenario: No extra space
- **WHEN** the cursor is at the start of the field, after a space or newline or an opening bracket or quote, or the dictated text begins with punctuation
- **THEN** no space is added

#### Scenario: Field refuses the commit
- **WHEN** no input connection is available when a take completes
- **THEN** the text is placed on the clipboard and the keyboard says so

### Requirement: Recording state is visible and controllable
The keyboard SHALL show whether it is idle, recording, transcribing, or in error, SHALL let the user stop a recording and cancel a take, and SHALL keep the recording retryable when transcription fails, except for incognito takes.

#### Scenario: Cancelling
- **WHEN** the user cancels during recording
- **THEN** recording stops and nothing is inserted

#### Scenario: Keyboard hidden mid-recording
- **WHEN** the keyboard is dismissed or the user switches apps while recording
- **THEN** the recording is stopped and the take is processed or kept as a recoverable recording, never left running in the background

#### Scenario: Failed take is retryable
- **WHEN** transcription of a take that is not incognito fails
- **THEN** the recording stays on the device and can be retried from Home

### Requirement: Microphone permission handoff
When the microphone permission is not granted, the keyboard SHALL NOT start recording and SHALL send the user to the app to grant it, then return to a ready state once it is granted.

#### Scenario: First use without permission
- **WHEN** the user taps the mic and RECORD_AUDIO is not granted
- **THEN** the keyboard explains why and opens the app's permission flow

### Requirement: Voice-only keyboard surface
The keyboard SHALL present a mic button as its main control, usable by tap (toggle) or by holding (talk while held), and SHALL NOT include a letter or symbol layout. It SHALL include a settings key that opens the OpenWispr app, a space bar, a backspace key (with repeat), and an enter key that performs the field's IME action. Holding the space bar SHALL enter a cursor mode in which sliding left or right moves the cursor, without reading the field's text.

#### Scenario: Hold to talk
- **WHEN** the user holds the mic button, speaks, and releases
- **THEN** recording ends on release and the processed text is inserted

#### Scenario: Settings key opens the app
- **WHEN** the user taps the settings key
- **THEN** the OpenWispr app opens in front of the current app

#### Scenario: Settings key during a take
- **WHEN** the user taps the settings key while recording
- **THEN** the app opens and the take ends as it does when the keyboard is hidden mid-recording

#### Scenario: No way to get stuck
- **WHEN** the keyboard is showing
- **THEN** the user can leave it through Android's keyboard switcher, or by holding the settings key, which opens Android's keyboard picker

#### Scenario: Space bar
- **WHEN** the user taps the space bar and lifts before the hold delay
- **THEN** a space is inserted at the cursor

#### Scenario: Hold and slide to move the cursor
- **WHEN** the user holds the space bar past the hold delay and slides left or right
- **THEN** the cursor moves one character per fixed step of horizontal travel in the direction of the slide, and a short haptic tick marks the start of cursor mode

#### Scenario: Lifting after cursor mode
- **WHEN** the user lifts their finger after cursor mode started, whether or not the cursor moved
- **THEN** no space is inserted

#### Scenario: Cursor mode in any field
- **WHEN** the attached field is a password or incognito field
- **THEN** cursor mode still works, because it reads and records nothing

#### Scenario: Fixing a dictation
- **WHEN** the user presses backspace
- **THEN** a character before the cursor is deleted, repeating while held

#### Scenario: Enter follows the field's action
- **WHEN** the field declares a Search or Send action
- **THEN** enter performs that action instead of inserting a newline

### Requirement: Password fields are not dictated into
The keyboard SHALL NOT record, transcribe, or send audio for password fields, and SHALL NOT log or store their content.

#### Scenario: Password field
- **WHEN** the attached field is a password field
- **THEN** the mic control is disabled and the settings, backspace and enter keys still work

### Requirement: Incognito fields are dictated into without history
The keyboard SHALL allow dictation into fields that ask not to be learned from (incognito and private browsing fields). It SHALL NOT save such a take to history or as the last dictation, and SHALL NOT leave its audio or text on the device once the take ends, however it ends. Whether a take is incognito SHALL be decided by the field it started in.

#### Scenario: Incognito search field
- **WHEN** the attached field sets the no-personalized-learning flag and is not a password field
- **THEN** the mic works and the text is inserted, and no history entry is written

#### Scenario: Incognito take is delivered
- **WHEN** an incognito take is inserted into the field, or copied to the clipboard because no field is attached
- **THEN** its recording and transcript are deleted from the device, even when Keep history is on

#### Scenario: Incognito take fails or is cancelled
- **WHEN** an incognito take fails, is cancelled, or is cut off because the keyboard closed
- **THEN** its recording is deleted, nothing for it appears on Home, and the user can dictate again

#### Scenario: Field changes mid-take
- **WHEN** a take starts in an incognito field and the keyboard attaches to an ordinary field before it finishes
- **THEN** the take is still treated as incognito

### Requirement: Keyboard setup and status in the app
The app SHALL show whether the keyboard is enabled and whether it is the active keyboard, and SHALL offer buttons that open the system screens to enable and switch to it, in onboarding and in Settings.

#### Scenario: Not yet enabled
- **WHEN** the keyboard is not enabled in system settings
- **THEN** Settings shows it as off with a button to open the keyboard settings

#### Scenario: Enabled but not selected
- **WHEN** the keyboard is enabled but another keyboard is active
- **THEN** Settings shows it as enabled and offers to open the keyboard picker

### Requirement: Coexists with the bubble
Enabling or using the keyboard SHALL NOT change, disable, or require the floating bubble or Accessibility auto-insert, and they SHALL NOT insert the same dictation twice.

#### Scenario: Both available
- **WHEN** the keyboard is active and the bubble is also on
- **THEN** a dictation started from the keyboard is inserted once, by the keyboard

### Requirement: Privacy parity
The keyboard SHALL NOT transmit, store or log field content, and SHALL read at most the one character before the cursor, only to decide whether a dictation needs a leading space. It SHALL send audio only as the user's selected speech engine would for the bubble, and SHALL honor the user's keep-history setting.

#### Scenario: Field content stays on the device
- **WHEN** the user uses backspace or enter
- **THEN** no field content is sent over the network, stored, or logged

### Requirement: Hand-off from another keyboard's voice key
The keyboard SHALL declare an input method subtype of mode `voice`, placed ahead of its normal keyboard subtype, so other keyboards that offer a voice shortcut can switch to it. When entered through that subtype it SHALL start a dictation immediately and, when the take ends, return to the keyboard the user came from. Entering any other way SHALL NOT auto-start or auto-return.

#### Scenario: Another keyboard offers the voice shortcut
- **WHEN** OpenWispr is enabled and another keyboard such as HeliBoard looks for a voice input method
- **THEN** OpenWispr is offered as that keyboard's voice shortcut

#### Scenario: Mic key starts dictation
- **WHEN** the user taps the other keyboard's mic key and the keyboard switches to OpenWispr through its voice subtype
- **THEN** recording starts at once, without a second tap, in the tap-to-toggle style

#### Scenario: Returns after the take
- **WHEN** a take started by the hand-off is delivered, cancelled, or fails
- **THEN** the keyboard switches back to the previous keyboard

#### Scenario: Normal selection is unchanged
- **WHEN** the user picks OpenWispr from the keyboard switcher or system settings
- **THEN** it shows the mic button idle and stays until the user switches away, as before

#### Scenario: Entered once only
- **WHEN** the keyboard was entered through the voice subtype and the take has started
- **THEN** later showings of the keyboard, such as a rotation or re-focus, do not start another take

#### Scenario: Password field
- **WHEN** the keyboard is entered through the voice subtype into a password field
- **THEN** no recording starts and the mic stays disabled as usual

#### Scenario: Microphone not allowed
- **WHEN** the keyboard is entered through the voice subtype without the microphone permission
- **THEN** the keyboard explains it and opens the permission flow, and does not switch away

### Requirement: One take at a time
The keyboard SHALL run at most one take at a time. Mic presses that arrive while a take is starting SHALL be ignored, and a recording SHALL NOT start while another is in progress.

#### Scenario: Double tap on the mic
- **WHEN** the user taps the mic twice in quick succession from idle
- **THEN** exactly one recording starts, and the microphone is opened once

#### Scenario: Tap during a take
- **WHEN** a take is recording and the user taps the mic
- **THEN** the tap stops that take and no second recording starts
