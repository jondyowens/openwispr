## MODIFIED Requirements

### Requirement: Voice-only keyboard surface
The keyboard SHALL present a mic button as its main control, usable by tap (toggle) or by holding (talk while held), and SHALL NOT include a letter or symbol layout. It SHALL include a key to switch to another keyboard, a space bar, a backspace key (with repeat), and an enter key that performs the field's IME action. Holding the space bar SHALL enter a cursor mode in which sliding left or right moves the cursor, without reading the field's text.

#### Scenario: Hold to talk
- **WHEN** the user holds the mic button, speaks, and releases
- **THEN** recording ends on release and the processed text is inserted

#### Scenario: No way to get stuck
- **WHEN** the keyboard is showing
- **THEN** a switch-keyboard key is always visible and moves to the previous or next keyboard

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
