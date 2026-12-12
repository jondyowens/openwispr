package com.voicerewriter

import android.content.Context
import android.content.pm.PackageManager
import com.voicerewriter.textproc.AppContext.Category
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`

/**
 * Characterisation tests for [DictationController]: they pin what the pipeline does today so
 * a keyboard can depend on it. Nothing here asserts new behaviour.
 *
 * The controller needs a Context only for the mic permission and for constructing its
 * recorder, so a mock with the permission denied is enough to reach every decision below
 * without a device.
 */
class DictationControllerTest {

    private lateinit var ctx: Context
    private lateinit var controller: DictationController

    // A cloud STT provider: the default "local" one resolves models through the Context.
    private val cloud = Settings(sttProvider = "custom", sttEndpoint = "https://example.invalid")

    @Before fun setUp() {
        ctx = mock(Context::class.java)
        `when`(ctx.applicationContext).thenReturn(ctx)
        `when`(ctx.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO))
            .thenReturn(PackageManager.PERMISSION_DENIED)
        controller = DictationController(ctx, CoroutineScope(Dispatchers.Unconfined))
    }

    // ---- stage transitions ----

    @Test fun startsIdle() {
        assertEquals(DictationController.Stage.IDLE, controller.stage.value)
        assertNull(controller.error.value)
    }

    @Test fun startWithoutMicPermissionFailsInsteadOfRecording() {
        controller.start(cloud, hostPkg = "com.example.app")
        assertEquals(DictationController.Stage.ERROR, controller.stage.value)
        assertEquals("Microphone permission denied.", controller.error.value)
    }

    @Test fun stopWhenNotRecordingIsANoOp() {
        controller.stop(cloud)
        assertEquals(DictationController.Stage.IDLE, controller.stage.value)
    }

    @Test fun cancelReturnsToIdle() {
        controller.start(cloud, hostPkg = null) // errors: no mic
        controller.cancel()
        assertEquals(DictationController.Stage.IDLE, controller.stage.value)
    }

    // ---- delivery ----

    @Test fun processWithPolishOffEmitsTheCleanedTextOnce() {
        val takes = mutableListOf<DictationController.Take>()
        controller.onTake = { takes += it }
        val s = cloud.copy(polishLevel = PolishLevel.OFF)

        controller.process(s, "hello there world")

        assertEquals(1, takes.size)
        assertEquals("hello there world", takes[0].transcript)
        assertEquals(DictationController.Stage.REVIEW, controller.stage.value)
        assertFalse(takes[0].onDevice)
    }

    @Test fun blankResultIsAnErrorNotAnEmptyTake() {
        val takes = mutableListOf<DictationController.Take>()
        controller.onTake = { takes += it }

        controller.process(cloud.copy(polishLevel = PolishLevel.OFF), "   ")

        assertTrue(takes.isEmpty())
        assertEquals(DictationController.Stage.ERROR, controller.stage.value)
        assertEquals("Nothing to insert. Try again.", controller.error.value)
    }

    // ---- discardPending ----

    @Test fun discardPendingLeavesAReviewedTakeOnScreen() {
        controller.process(cloud.copy(polishLevel = PolishLevel.OFF), "hello there world")
        controller.discardPending()
        assertEquals(DictationController.Stage.REVIEW, controller.stage.value)
    }

    @Test fun discardPendingKeepsTheErrorMessage() {
        controller.process(cloud.copy(polishLevel = PolishLevel.OFF), "   ") // errors: blank
        controller.discardPending()
        assertEquals(DictationController.Stage.ERROR, controller.stage.value)
        assertEquals("Nothing to insert. Try again.", controller.error.value)
    }

    // ---- skipPolish ----

    @Test fun polishSkippedWhenOff() {
        assertTrue(controller.skipPolish(cloud.copy(polishLevel = PolishLevel.OFF), "one two three four five", false))
    }

    @Test fun polishSkippedBelowFourWords() {
        assertTrue(controller.skipPolish(cloud.copy(polishLevel = PolishLevel.FULL), "one two three", false))
    }

    @Test fun polishRunsForALongEnoughSingleLine() {
        assertFalse(controller.skipPolish(cloud.copy(polishLevel = PolishLevel.FULL), "one two three four", false))
    }

    @Test fun polishSkippedForMultiLineText() {
        assertTrue(controller.skipPolish(cloud.copy(polishLevel = PolishLevel.FULL), "1. a b\n2. c d", false))
    }

    @Test fun codeSkipsPolishBelowFullOnly() {
        val text = "git commit dash m fix the bug"
        assertTrue(controller.skipPolish(cloud.copy(polishLevel = PolishLevel.MEDIUM), text, isCode = true))
        assertFalse(controller.skipPolish(cloud.copy(polishLevel = PolishLevel.FULL), text, isCode = true))
    }

    // ---- clean ----

    @Test fun cleanLeavesTextAloneWhenDeterministicCleanupIsOff() {
        val s = cloud.copy(deterministicCleanup = false)
        assertEquals("um hello there", controller.clean(s, "um hello there", isCode = false))
    }

    @Test fun cleanLeavesNonEnglishAlone() {
        val s = cloud.copy(sttLanguage = "de")
        assertEquals("um hallo welt", controller.clean(s, "um hallo welt", isCode = false))
    }

    @Test fun cleanRemovesEnglishFillers() {
        val out = controller.clean(cloud, "um send it to bob", isCode = false)
        assertFalse(out, out.lowercase().contains("um "))
        assertTrue(out, out.contains("bob", ignoreCase = true))
    }

    // ---- dropChatTerminalPeriod ----

    @Test fun chatDropsASingleTrailingPeriod() {
        assertEquals("On my way", controller.dropChatTerminalPeriod("On my way.", Category.CHAT))
        assertEquals("On my way", controller.dropChatTerminalPeriod("On my way.", Category.SOCIAL))
    }

    @Test fun nonChatKeepsThePeriod() {
        assertEquals("On my way.", controller.dropChatTerminalPeriod("On my way.", Category.GENERIC))
    }

    @Test fun chatKeepsEllipsesQuestionsAndMultiSentenceText() {
        assertEquals("Hmm...", controller.dropChatTerminalPeriod("Hmm...", Category.CHAT))
        assertEquals("On my way?", controller.dropChatTerminalPeriod("On my way?", Category.CHAT))
        assertEquals("Hi. On my way.", controller.dropChatTerminalPeriod("Hi. On my way.", Category.CHAT))
    }

    // ---- friendlyError ----

    @Test fun friendlyErrorMapsNetworkTimeoutAndKeyFailures() {
        assertTrue(controller.friendlyError(java.net.UnknownHostException("x")).startsWith("No connection"))
        assertEquals("That took too long. Try again.", controller.friendlyError(java.net.SocketTimeoutException("x")))
        assertEquals("Check your API key in Settings.", controller.friendlyError(RuntimeException("HTTP 401")))
        assertEquals("boom", controller.friendlyError(RuntimeException("boom")))
        assertNotNull(controller.friendlyError(RuntimeException()))
    }
}
