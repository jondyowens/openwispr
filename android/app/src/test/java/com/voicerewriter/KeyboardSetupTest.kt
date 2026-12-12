package com.voicerewriter

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardSetupTest {

    private val cls = "com.voicerewriter.OpenWisprKeyboardService"

    @Test fun recognisesOurKeyboardById() {
        assertTrue(SetupUtils.isOurKeyboard("com.voicerewriter/$cls", "com.voicerewriter"))
    }

    @Test fun recognisesTheDebugBuildUnderItsOwnPackage() {
        assertTrue(SetupUtils.isOurKeyboard("com.voicerewriter.dev/$cls", "com.voicerewriter.dev"))
    }

    @Test fun doesNotMatchTheOtherBuildOfTheSameApp() {
        assertFalse(SetupUtils.isOurKeyboard("com.voicerewriter.dev/$cls", "com.voicerewriter"))
        assertFalse(SetupUtils.isOurKeyboard("com.voicerewriter/$cls", "com.voicerewriter.dev"))
    }

    @Test fun ignoresOtherKeyboards() {
        assertFalse(SetupUtils.isOurKeyboard("helium314.keyboard/.latin.LatinIME", "com.voicerewriter"))
        assertFalse(SetupUtils.isOurKeyboard("com.voicerewriter/com.voicerewriter.SomethingElse", "com.voicerewriter"))
    }

    @Test fun nullOrMalformedIdIsNotOurs() {
        assertFalse(SetupUtils.isOurKeyboard(null, "com.voicerewriter"))
        assertFalse(SetupUtils.isOurKeyboard("", "com.voicerewriter"))
        assertFalse(SetupUtils.isOurKeyboard("com.voicerewriter", "com.voicerewriter"))
    }
}
