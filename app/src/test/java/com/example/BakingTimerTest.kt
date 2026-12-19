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
}
