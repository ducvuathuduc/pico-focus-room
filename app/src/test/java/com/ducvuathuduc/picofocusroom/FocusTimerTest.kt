package com.ducvuathuduc.picofocusroom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusTimerTest {
    @Test
    fun customSessionStartsAndResetsAtItsOwnDuration() {
        val initial = FocusTimerState(300)
        val running = initial.start(10_000)
        assertEquals(123_000L, running.frameAt(187_000).remainingMillis)
        assertEquals(0.59f, running.frameAt(187_000).progress, 0.00001f)
        for (timer in listOf(initial, running.reset())) {
            val frame = timer.frameAt(187_000)
            assertFalse(frame.isRunning)
            assertEquals(300_000L, frame.remainingMillis)
            assertEquals("05:00", frame.label)
            assertEquals(0f, frame.progress, 0f)
        }
    }

    @Test
    fun stalledDisplayCatchesUpAndStaysFinished() {
        val timer = FocusTimerState().start(0)
        assertEquals("24:58", timer.frameAt(2_400).label)
        assertEquals("20:00", timer.frameAt(300_000).label)
        assertEquals("00:01", timer.frameAt(1_499_999).label)
        for (time in listOf(1_500_000L, 1_500_001L, 2_000_000L)) {
            val frame = timer.frameAt(time)
            assertTrue(frame.isFinished)
            assertFalse(frame.isRunning)
            assertEquals("00:00", frame.label)
            assertEquals(1f, frame.progress, 0f)
        }
    }

    @Test
    fun rapidPauseResumeRetainsSubsecondTimeAndExcludesPausedIntervals() {
        var timer = FocusTimerState(300)
        repeat(1_000) { index ->
            val start = index * 1_000L
            timer = timer.start(start).pause(start + 1)
        }
        val frame = timer.frameAt(1_000_000)
        assertEquals(1_000L, frame.elapsedMillis)
        assertEquals(299_000L, frame.remainingMillis)
        assertFalse(frame.isRunning)
    }

    @Test
    fun stalePauseCannotRestartAnExpiredSession() {
        val finished = FocusTimerState(5).start(1_000).pause(6_010)
        assertTrue(finished.frameAt(6_020).isFinished)
        val restarted = finished.start(7_000).frameAt(7_000)
        assertTrue(restarted.isRunning)
        assertEquals("00:05", restarted.label)
    }
}
