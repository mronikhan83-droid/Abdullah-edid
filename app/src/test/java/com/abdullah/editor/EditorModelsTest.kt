package com.abdullah.editor

import com.abdullah.editor.model.clampTrimRange
import com.abdullah.editor.model.formatDurationMs
import org.junit.Assert.assertEquals
import org.junit.Test

class EditorModelsTest {

    @Test
    fun formatDurationMs_formatsMinutesSecondsAndTenths() {
        assertEquals("00:00.0", formatDurationMs(0L))
        assertEquals("00:05.3", formatDurationMs(5350L))
        assertEquals("02:15.9", formatDurationMs(135_900L))
        assertEquals("1:01:05", formatDurationMs(3_665_000L))
    }

    @Test
    fun clampTrimRange_enforcesBoundsAndMinDuration() {
        val (start, end) = clampTrimRange(startMs = 9_900L, endMs = 10_000L, durationMs = 10_000L)
        assertEquals(9_500L, start)
        assertEquals(10_000L, end)

        val (zeroStart, zeroEnd) = clampTrimRange(startMs = -100L, endMs = 12_000L, durationMs = 10_000L)
        assertEquals(0L, zeroStart)
        assertEquals(10_000L, zeroEnd)
    }

    @Test
    fun clampTrimRange_handlesZeroOrShortDurations() {
        assertEquals(0L to 0L, clampTrimRange(100L, 500L, 0L))
        assertEquals(0L to 300L, clampTrimRange(50L, 200L, 300L))
    }
}
