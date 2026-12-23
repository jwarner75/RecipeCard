package com.example

import com.example.ui.components.BakingTimerFormatter
import com.example.ui.components.BakingTimerState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BakingTimerTest {

    @Test
    fun formatsSecondsMinutesAndHours() {
        assertEquals("00:00", BakingTimerFormatter.formatDuration(0))
        assertEquals("00:09", BakingTimerFormatter.formatDuration(9))
        assertEquals("05:30", BakingTimerFormatter.formatDuration(330))
        assertEquals("1:00:00", BakingTimerFormatter.formatDuration(3600))
        assertEquals("1:15:05", BakingTimerFormatter.formatDuration(4505))
        assertEquals("00:00", BakingTimerFormatter.formatDuration(-10))
    }

    @Test
    fun presetsAndAdjustmentsUpdateTimerState() {
        val state = BakingTimerState(initialSeconds = 600)
        assertEquals(600, state.remainingSeconds)
        assertEquals(1f, state.progress, 0.001f)

        state.setPresetMinutes(30)
        assertEquals(1800, state.totalSeconds)
        assertEquals(1800, state.remainingSeconds)
        assertFalse(state.isRunning)

        state.adjustSeconds(-300)
        assertEquals(1500, state.remainingSeconds)

        state.adjustSeconds(60)
        assertEquals(1560, state.remainingSeconds)

        state.adjustSeconds(-99999)
        assertEquals(0, state.remainingSeconds)

        state.reset()
        assertEquals(BakingTimerFormatter.DEFAULT_DURATION_SECONDS, state.remainingSeconds)
        assertTrue(state.totalSeconds > 0)
    }

    @Test
    fun programsHoursMinutesSecondsAndSavedLabels() {
        assertEquals(5400, BakingTimerFormatter.hmsToSeconds(1, 30, 0))
        assertEquals(Triple(1, 30, 0), BakingTimerFormatter.secondsToHms(5400))
        assertEquals("1:30:00", BakingTimerFormatter.formatDuration(5400))

        val state = BakingTimerState()
        state.setDurationHms(hours = 1, minutes = 30, seconds = 0, label = "First Rise (Bread)")
        assertEquals(5400, state.totalSeconds)
        assertEquals(5400, state.remainingSeconds)
        assertEquals("First Rise (Bread)", state.activeLabel)
        assertFalse(state.isRunning)

        state.setDurationHms(hours = 0, minutes = 30, seconds = 0, label = "Second Rise (Bread)")
        assertEquals(1800, state.totalSeconds)
        assertEquals("30:00", BakingTimerFormatter.formatDuration(state.remainingSeconds))
        assertEquals("Second Rise (Bread)", state.activeLabel)

        // Setting a custom unlabelled time clears the previous saved label
        state.setDurationSeconds(900)
        assertEquals(null, state.activeLabel)
        assertEquals(900, state.remainingSeconds)
    }

    @Test
    fun formatDurationUsesAsciiDigitsUnderNonUsLocale() {
        val original = java.util.Locale.getDefault()
        try {
            java.util.Locale.setDefault(java.util.Locale.forLanguageTag("ar-EG"))
            assertEquals("1:05:09", BakingTimerFormatter.formatDuration(3909))
            assertEquals("08:04", BakingTimerFormatter.formatDuration(484))
        } finally {
            java.util.Locale.setDefault(original)
        }
    }
}

