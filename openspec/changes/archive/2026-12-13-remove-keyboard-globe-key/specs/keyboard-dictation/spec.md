## MODIFIED Requirements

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
