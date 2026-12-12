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
}
