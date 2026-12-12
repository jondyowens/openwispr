package com.voicerewriter

import android.text.InputType
import android.view.inputmethod.EditorInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardFieldTest {

    private val text = InputType.TYPE_CLASS_TEXT

    @Test fun passwordVariationsAreSensitive() {
        for (v in listOf(
            InputType.TYPE_TEXT_VARIATION_PASSWORD,
            InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
            InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD,
        )) assertTrue(KeyboardField.isSensitive(text or v, 0))
    }

    @Test fun numericPasswordIsSensitive() {
        assertTrue(KeyboardField.isSensitive(InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD, 0))
    }

    @Test fun incognitoIsNotSensitiveButIsIncognito() {
        assertFalse(KeyboardField.isSensitive(text, EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING))
        assertTrue(KeyboardField.isIncognito(EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING or EditorInfo.IME_ACTION_SEARCH))
        assertFalse(KeyboardField.isIncognito(EditorInfo.IME_ACTION_SEARCH))
    }

    @Test fun incognitoPasswordStaysSensitive() {
        assertTrue(KeyboardField.isSensitive(text or InputType.TYPE_TEXT_VARIATION_PASSWORD, EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING))
    }

    @Test fun ordinaryFieldsAreNotSensitive() {
        assertFalse(KeyboardField.isSensitive(text, 0))
        assertFalse(KeyboardField.isSensitive(text or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS, 0))
        assertFalse(KeyboardField.isSensitive(InputType.TYPE_CLASS_NUMBER, 0))
        assertFalse(KeyboardField.isSensitive(0, EditorInfo.IME_ACTION_SEND))
    }

    @Test fun enterPerformsTheDeclaredAction() {
        assertEquals(EditorInfo.IME_ACTION_SEARCH, KeyboardField.enterAction(text, EditorInfo.IME_ACTION_SEARCH))
        assertEquals(EditorInfo.IME_ACTION_SEND, KeyboardField.enterAction(text, EditorInfo.IME_ACTION_SEND or EditorInfo.IME_FLAG_NO_EXTRACT_UI))
    }

    @Test fun enterInsertsANewlineWithoutAnAction() {
        assertNull(KeyboardField.enterAction(text, EditorInfo.IME_ACTION_NONE))
        assertNull(KeyboardField.enterAction(text, EditorInfo.IME_ACTION_UNSPECIFIED))
    }

    @Test fun enterInsertsANewlineWhenTheFieldOptsOutOrIsMultiLine() {
        assertNull(KeyboardField.enterAction(text, EditorInfo.IME_ACTION_SEND or EditorInfo.IME_FLAG_NO_ENTER_ACTION))
        assertNull(KeyboardField.enterAction(text or InputType.TYPE_TEXT_FLAG_MULTI_LINE, EditorInfo.IME_ACTION_SEND))
    }

    @Test fun deliveryCommitsWhenAttachedAndFallsBackToClipboardOtherwise() {
        assertEquals(KeyboardField.Target.COMMIT, KeyboardField.deliveryTarget(true))
        assertEquals(KeyboardField.Target.CLIPBOARD, KeyboardField.deliveryTarget(false))
    }

    @Test fun spaceAfterAWordOrSentence() {
        assertEquals(" ", KeyboardField.leadingSpace("a", "Come on"))
        assertEquals(" ", KeyboardField.leadingSpace(".", "Come on"))
        assertEquals(" ", KeyboardField.leadingSpace(",", "and then"))
    }

    @Test fun noSpaceAtTheStartOrAfterWhitespaceOrOpeners() {
        assertEquals("", KeyboardField.leadingSpace(null, "Hello"))
        assertEquals("", KeyboardField.leadingSpace("", "Hello"))
        assertEquals("", KeyboardField.leadingSpace(" ", "Hello"))
        assertEquals("", KeyboardField.leadingSpace("\n", "Hello"))
        assertEquals("", KeyboardField.leadingSpace("(", "Hello"))
        assertEquals("", KeyboardField.leadingSpace("\u201C", "Hello"))
    }

    @Test fun noSpaceBeforePunctuationOrBlankText() {
        assertEquals("", KeyboardField.leadingSpace("d", ", and so on"))
        assertEquals("", KeyboardField.leadingSpace("d", "."))
        assertEquals("", KeyboardField.leadingSpace("d", ""))
        assertEquals("", KeyboardField.leadingSpace("d", " already spaced"))
    }

    @Test fun dragBelowOneStepMovesNothing() {
        val m = KeyboardField.cursorMove(9f, 10f)
        assertEquals(0, m.steps)
        assertEquals(9f, m.remainder, 0.001f)
    }

    @Test fun exactlyOneStepMovesOne() {
        val m = KeyboardField.cursorMove(10f, 10f)
        assertEquals(1, m.steps)
        assertEquals(0f, m.remainder, 0.001f)
    }

    @Test fun severalStepsKeepTheRemainder() {
        val m = KeyboardField.cursorMove(37f, 10f)
        assertEquals(3, m.steps)
        assertEquals(7f, m.remainder, 0.001f)
    }

    @Test fun leftDragMovesNegativeSteps() {
        val m = KeyboardField.cursorMove(-25f, 10f)
        assertEquals(-2, m.steps)
        assertEquals(-5f, m.remainder, 0.001f)
    }

    @Test fun reversingKeepsTheRemainder() {
        val right = KeyboardField.cursorMove(7f, 10f)
        val shortBack = KeyboardField.cursorMove(right.remainder - 12f, 10f) // 12 px back: still under a step
        assertEquals(0, shortBack.steps)
        assertEquals(-5f, shortBack.remainder, 0.001f)
        val back = KeyboardField.cursorMove(right.remainder - 17f, 10f) // 17 px back: one step left
        assertEquals(-1, back.steps)
        assertEquals(0f, back.remainder, 0.001f)
    }

    @Test fun zeroOrNegativeStepSizeMovesNothing() {
        assertEquals(0, KeyboardField.cursorMove(100f, 0f).steps)
        assertEquals(0, KeyboardField.cursorMove(100f, -5f).steps)
    }

    @Test fun voiceSubtypeAutoStarts() {
        assertTrue(KeyboardField.shouldAutoStart("voice", sensitive = false, alreadyHandled = false))
        assertTrue(KeyboardField.shouldAutoStart("VOICE", sensitive = false, alreadyHandled = false))
    }

    @Test fun otherSubtypesDoNotAutoStart() {
        assertFalse(KeyboardField.shouldAutoStart("keyboard", sensitive = false, alreadyHandled = false))
        assertFalse(KeyboardField.shouldAutoStart(null, sensitive = false, alreadyHandled = false))
        assertFalse(KeyboardField.shouldAutoStart("", sensitive = false, alreadyHandled = false))
    }

    @Test fun sensitiveFieldsAndRepeatArrivalsDoNotAutoStart() {
        assertFalse(KeyboardField.shouldAutoStart("voice", sensitive = true, alreadyHandled = false))
        assertFalse(KeyboardField.shouldAutoStart("voice", sensitive = false, alreadyHandled = true))
    }

    @Test fun returnsOnlyForHandoffTakesOnApi28Plus() {
        assertTrue(KeyboardField.shouldReturnAfterTake(handoffTake = true, sdk = 28))
        assertTrue(KeyboardField.shouldReturnAfterTake(handoffTake = true, sdk = 36))
        assertFalse(KeyboardField.shouldReturnAfterTake(handoffTake = true, sdk = 27))
        assertFalse(KeyboardField.shouldReturnAfterTake(handoffTake = false, sdk = 36))
    }

    // ---- one take at a time ----

    @Test fun takesBeginFromIdleErrorOrReview() {
        for (stage in listOf(DictationController.Stage.IDLE, DictationController.Stage.ERROR, DictationController.Stage.REVIEW)) {
            assertTrue(stage.name, KeyboardField.canBeginTake(stage, starting = false))
        }
    }

    @Test fun noTakeBeginsWhileOneIsLive() {
        for (stage in listOf(
            DictationController.Stage.WAITING_MODEL, DictationController.Stage.RECORDING,
            DictationController.Stage.TRANSCRIBING, DictationController.Stage.CORRECTING,
        )) {
            assertFalse(stage.name, KeyboardField.canBeginTake(stage, starting = false))
        }
    }

    @Test fun noTakeBeginsWhileOneIsStarting() {
        for (stage in DictationController.Stage.values()) {
            assertFalse(stage.name, KeyboardField.canBeginTake(stage, starting = true))
        }
    }

    // ---- incognito ----

    @Test fun onlyNonIncognitoTakesKeepTheirAudio() {
        assertTrue(KeyboardField.keepsAudio(incognito = false))
        assertFalse(KeyboardField.keepsAudio(incognito = true))
    }
}
