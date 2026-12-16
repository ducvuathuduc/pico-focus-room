package com.ducvuathuduc.picofocusroom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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

    @Test
    fun recreationCountsRunningTimeAcrossRepeatedBackgroundIntervals() {
        val original = FocusTimerState(300).start(1_000)
        val first = checkNotNull(FocusTimerState.restore(original.saveAt(3_250), 11_500))
        assertEquals(289_500L, first.frameAt(11_500).remainingMillis)
        assertTrue(first.frameAt(11_500).isRunning)
        val second = checkNotNull(FocusTimerState.restore(first.saveAt(11_650), 19_761))
        assertEquals(original.frameAt(19_761), second.frameAt(19_761))
        assertEquals("05:00", second.reset().frameAt(19_761).label)
    }

    @Test
    fun recreationOfPausedSessionKeepsExactTimeAndBreathingPhase() {
        val paused = FocusTimerState(5).start(1_000).pause(3_250)
        val restored = checkNotNull(FocusTimerState.restore(paused.saveAt(3_300), 80_000))
        assertEquals(paused.frameAt(3_250), restored.frameAt(80_000))
        assertFalse(restored.frameAt(80_000).isRunning)
        val resumed = restored.start(90_000)
        assertEquals(1L, resumed.frameAt(92_749).remainingMillis)
        assertTrue(resumed.frameAt(92_750).isFinished)
    }

    @Test
    fun expirationBeforeOrDuringRecreationStaysFinishedUntilExplicitRestart() {
        val timer = FocusTimerState(5).start(1_000)
        for (savedAt in listOf(1_000L, 5_999L, 6_000L, 7_000L)) {
            val restored = checkNotNull(FocusTimerState.restore(timer.saveAt(savedAt), 9_000))
            val end = restored.frameAt(9_000)
            assertEquals(0L, end.remainingMillis)
            assertTrue(end.isFinished)
            assertFalse(end.isRunning)
            assertEquals(1f, end.progress, 0f)
            assertEquals("00:05", restored.start(9_001).frameAt(9_001).label)
        }
    }

    @Test
    fun savedResetSurvivesRecreationAndInvalidSnapshotsAreRejected() {
        val reset = FocusTimerState(5).start(0).reset()
        val restored = checkNotNull(FocusTimerState.restore(reset.saveAt(1_000), 99_000))
        assertEquals(reset.frameAt(1_000), restored.frameAt(99_000))
        for (saved in listOf(
            longArrayOf(), longArrayOf(5, 0), longArrayOf(5, 0, 0, 0),
            longArrayOf(0, 0, -1), longArrayOf(Long.MAX_VALUE, 1, -1),
            longArrayOf(5, -1, -1), longArrayOf(5, 5_001, -1), longArrayOf(5, 999, -2),
        )) {
            assertNull(FocusTimerState.restore(saved, 99_000))
        }
    }

    @Test
    fun breathingStrokeFitsInsideCompressedAndFullSizePanels() {
        val stroke = 14f
        for (diameter in listOf(16f, 24f, 80f, 320f)) {
            val start = breathingRingRadius(diameter, stroke, 0f)
            val expanded = breathingRingRadius(diameter, stroke, 4f)
            assertTrue(expanded > start)
            assertTrue(expanded + stroke / 2f <= diameter / 2f + 0.0001f)
            assertEquals(start, breathingRingRadius(diameter, stroke, 8f), 0.0001f)
        }
        assertEquals(0f, breathingRingRadius(10f, stroke, 4f), 0f)
    }

    @Test
    fun aMonotonicClockThatMovedBackFreezesAtTheSavedRemainder() {
        val running = FocusTimerState(5).start(10_000)
        val restored = checkNotNull(FocusTimerState.restore(running.saveAt(12_250), 100))
        assertFalse(restored.frameAt(100).isRunning)
        assertEquals(2_750L, restored.frameAt(20_000).remainingMillis)
        assertTrue(restored.start(20_000).frameAt(22_750).isFinished)
    }
}
