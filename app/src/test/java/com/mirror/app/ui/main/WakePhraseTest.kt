package com.mirror.app.ui.main

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The wake phrase must survive mistakes from the speech engine. */
class WakePhraseTest {

    @Test
    fun exactPhraseTriggers() {
        assertTrue(
            matchesWakePhrase("mirror mirror on the wall, who's the fairest of them all"),
        )
    }

    @Test
    fun shortPhraseTriggers() {
        assertTrue(matchesWakePhrase("mirror mirror on the wall"))
        assertTrue(matchesWakePhrase("Mirror, mirror!"))
        assertTrue(matchesWakePhrase("mirror on the wall"))
    }

    @Test
    fun misheardWordsTrigger() {
        assertTrue(matchesWakePhrase("mirror mirror on the war who is the fairest of them all"))
        assertTrue(matchesWakePhrase("mirra mirra on the wall"))
        assertTrue(matchesWakePhrase("mirror on the tall who's the fairist"))
    }

    @Test
    fun otherSpeechDoesNotTrigger() {
        assertFalse(matchesWakePhrase(""))
        assertFalse(matchesWakePhrase("hello there"))
        assertFalse(matchesWakePhrase("what time is it"))
        assertFalse(matchesWakePhrase("who's the fairest of them all"))
    }
}
