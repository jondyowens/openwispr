## ADDED Requirements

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
