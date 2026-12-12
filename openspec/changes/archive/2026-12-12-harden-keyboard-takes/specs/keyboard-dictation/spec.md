# Spec Delta

## MODIFIED Requirements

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

## ADDED Requirements

### Requirement: One take at a time
The keyboard SHALL run at most one take at a time. Mic presses that arrive while a take is starting SHALL be ignored, and a recording SHALL NOT start while another is in progress.

#### Scenario: Double tap on the mic
- **WHEN** the user taps the mic twice in quick succession from idle
- **THEN** exactly one recording starts, and the microphone is opened once

#### Scenario: Tap during a take
- **WHEN** a take is recording and the user taps the mic
- **THEN** the tap stops that take and no second recording starts
