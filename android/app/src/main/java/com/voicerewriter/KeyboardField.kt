package com.voicerewriter

import android.text.InputType
import android.view.inputmethod.EditorInfo

/**
 * Pure decisions the voice keyboard makes about the field it is attached to and where a
 * finished take goes. Kept free of Android services so they run in a plain JVM test.
 */
object KeyboardField {

    /**
     * Fields we will not record into: passwords. Dictated audio can leave the device, so a
     * password field stays off. Incognito fields are a different case, see [isIncognito].
     */
    fun isSensitive(inputType: Int, imeOptions: Int): Boolean {
        val cls = inputType and InputType.TYPE_MASK_CLASS
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        return when (cls) {
            InputType.TYPE_CLASS_TEXT ->
                variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                    variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                    variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
            InputType.TYPE_CLASS_NUMBER -> variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
            else -> false
        }
    }

    /**
     * The field asked the keyboard not to learn from it ([EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING],
     * which incognito and private tabs set). Dictation still works there; the take is just not
     * kept in history.
     */
    fun isIncognito(imeOptions: Int): Boolean =
        imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING != 0

    /**
     * The IME action enter should perform (Search, Send, Go...), or null when it should insert a
     * newline instead: no action declared, the field opted out ([EditorInfo.IME_FLAG_NO_ENTER_ACTION]),
     * or it is a multi-line field where enter means a new line.
     */
    fun enterAction(inputType: Int, imeOptions: Int): Int? {
        val action = imeOptions and EditorInfo.IME_MASK_ACTION
        if (action == EditorInfo.IME_ACTION_NONE || action == EditorInfo.IME_ACTION_UNSPECIFIED) return null
        if (imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION != 0) return null
        if (inputType and InputType.TYPE_TEXT_FLAG_MULTI_LINE != 0) return null
        return action
    }

    /**
     * A space to put before [text] so back-to-back dictations do not run together
     * ("Wednesday." then "Come on" would otherwise land as "Wednesday.Come on").
     *
     * [before] is the single character before the cursor, or null/empty at the start of a field or
     * when it could not be read. Nothing is added there, after whitespace, after an opening bracket
     * or quote, or when the new text starts with punctuation that belongs against the previous word.
     */
    fun leadingSpace(before: CharSequence?, text: String): String {
        val prev = before?.lastOrNull() ?: return ""
        if (prev.isWhitespace() || prev in OPENERS) return ""
        val first = text.firstOrNull() ?: return ""
        if (first.isWhitespace() || first in CLOSERS) return ""
        return " "
    }

    /** Whole cursor steps to take now, and the drag left over for the next move. */
    data class CursorMove(val steps: Int, val remainder: Float)

    /**
     * Turns horizontal drag into whole cursor steps. [drag] is the drag so far, including any
     * remainder carried from the last call, and [stepPx] is the travel per step. Positive is
     * right, negative is left. A non-positive [stepPx] moves nothing, so a bad density value can
     * never spin the cursor.
     */
    fun cursorMove(drag: Float, stepPx: Float): CursorMove {
        if (stepPx <= 0f) return CursorMove(0, 0f)
        val steps = (drag / stepPx).toInt() // truncates toward zero, so left and right agree
        return CursorMove(steps, drag - steps * stepPx)
    }

    /** The input method subtype mode other keyboards use to find a voice input method. */
    const val VOICE_MODE = "voice"

    /**
     * Whether to start dictating the moment the keyboard shows. True when it was entered through
     * its voice subtype (another keyboard's mic key), the field is not sensitive, and this
     * arrival has not already been acted on. [alreadyHandled] stops a rotation or re-focus from
     * starting a second take.
     */
    fun shouldAutoStart(subtypeMode: String?, sensitive: Boolean, alreadyHandled: Boolean): Boolean =
        VOICE_MODE.equals(subtypeMode, ignoreCase = true) && !sensitive && !alreadyHandled

    /**
     * Whether to go back to the previous keyboard once a take ends. Only for takes a hand-off
     * started, and only where the platform can name a previous keyboard (API 28).
     */
    fun shouldReturnAfterTake(handoffTake: Boolean, sdk: Int): Boolean = handoffTake && sdk >= 28

    /**
     * Whether a mic press may start a new take. Not while one is [starting] (settings still
     * loading, so the stage has not moved yet) and not while a take is live, so two quick taps
     * can never open the microphone twice. Idle, error and review are all free to start.
     */
    fun canBeginTake(stage: DictationController.Stage, starting: Boolean): Boolean =
        !starting && when (stage) {
            DictationController.Stage.IDLE,
            DictationController.Stage.ERROR,
            DictationController.Stage.REVIEW -> true
            DictationController.Stage.WAITING_MODEL,
            DictationController.Stage.RECORDING,
            DictationController.Stage.TRANSCRIBING,
            DictationController.Stage.CORRECTING -> false
        }

    /**
     * Whether a finished take keeps its saved audio and text (settled, retryable from Home when
     * history is on). An incognito take keeps nothing: it is deleted however it ends.
     */
    fun keepsAudio(incognito: Boolean): Boolean = !incognito

    private const val OPENERS ="([{\u201C\u2018\"'"
    private const val CLOSERS = ".,;:!?)]}\u201D\u2019%"

    enum class Target { COMMIT, CLIPBOARD }

    /** Commit to the attached field when there is one; otherwise the clipboard, so words are never lost. */
    fun deliveryTarget(hasConnection: Boolean): Target =
        if (hasConnection) Target.COMMIT else Target.CLIPBOARD
}
