package com.ducvuathuduc.picofocusroom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusSessionTest {
    @Test
    fun legacyRunningSnapshotSavedAtStartResumesAfterClockRollback() {
        val legacy = FocusTimerState(10).start(90_000).saveAt(90_000)
        val restored = checkNotNull(FocusSession.restore(legacy, 100))
        assertFalse(restored.frameAt(100).isRunning)
        assertEquals(10_000L, restored.frameAt(100).remainingMillis)
        assertEquals(SessionAction.RESUME, restored.actionAt(100))
        val resumed = restored.act(SessionAction.RESUME, 200)
        assertEquals(9_000L, resumed.frameAt(1_200).remainingMillis)
    }

    @Test
    fun queuedResetCannotDiscardANewerSession() {
        val old = FocusSession(10).act(SessionAction.START, 500)
        val newer = old.reset(old).act(SessionAction.START, 1_000).saveMarker("chapter 2", 1_500)
        assertSame(newer, newer.reset(old))
        assertTrue(newer.frameAt(2_000).isRunning)
        assertEquals("chapter 2", newer.marker)

        val cleared = newer.reset(newer)
        assertEquals("", cleared.marker)
        assertEquals(10_000L, cleared.frameAt(2_000).remainingMillis)
        assertEquals(SessionAction.START, cleared.actionAt(2_000))
    }

    @Test
    fun queuedClearCannotRemoveAReplacementOrRestartTheTimer() {
        val running = FocusSession(10).act(SessionAction.START, 500)
        val displayed = running.saveMarker("p. 12", 1_000)
        val replacement = displayed.saveMarker("p. 12", 1_500)

        assertSame(replacement, replacement.clearMarker(displayed))
        val cleared = replacement.clearMarker(replacement)
        assertEquals("", cleared.marker)
        assertEquals(running.frameAt(2_000), cleared.frameAt(2_000))
        assertSame(cleared, cleared.clearMarker(replacement))
    }

    @Test
    fun saveOnlyReplacesTheCueWithoutMovingTheRunningOrPausedClock() {
        val running = FocusSession(10).act(SessionAction.START, 500)
        val edit = MarkerEdit(running, MarkerDraft("  p. 12   line 5  "))
        val first = edit.saveIfCurrent(running, edit.draft, 2_875, MarkerAction.SAVE)
        assertEquals("p. 12   line 5", first.marker)
        val replaced = first.saveMarker("  p. 13  ", 3_250)
        assertEquals("p. 13", replaced.marker)
        for (time in listOf(3_250L, 3_500L, 10_499L, 10_500L)) {
            assertEquals(running.frameAt(time), replaced.frameAt(time))
        }
        val paused = replaced.act(SessionAction.PAUSE, 4_125)
        val changed = paused.saveMarker("p. 17", 50_000)
        assertEquals("p. 17", changed.marker)
        assertEquals(paused.frameAt(4_125), changed.frameAt(90_000))
        assertEquals(SessionAction.RESUME, changed.actionAt(90_000))
    }

    @Test
    fun saveOnlyRejectsInvalidStaleAndExpiredEdits() {
        val running = FocusSession(2).saveMarker("p. 10", 0).act(SessionAction.START, 500)
        val edit = MarkerEdit(running, MarkerDraft("p. 11"))
        for (bad in listOf("", "  ", "\u2003 \u00a0", "x\ny", "x".repeat(41))) {
            assertSame(running, running.saveMarker(bad, 1_000))
        }
        val paused = running.act(SessionAction.PAUSE, 1_100)
        assertSame(paused, edit.saveIfCurrent(paused, edit.draft, 1_200, MarkerAction.SAVE))
        assertSame(running, edit.saveIfCurrent(running, MarkerDraft("p. 12"), 1_500, MarkerAction.SAVE))
        assertSame(running, edit.saveIfCurrent(running, edit.draft, 2_500, MarkerAction.SAVE))
        assertEquals("p. 10", running.marker)
        assertTrue(running.frameAt(2_500).isFinished)
    }

    @Test
    fun aResumeCanOnlyRunOnceEvenIfTheSameCueIsPausedAgain() {
        val paused = FocusSession(10).act(SessionAction.START, 0).markAndPause("p. 12", 2_375)
        val resumed = paused.act(SessionAction.RESUME, 30_000, displayed = paused)
        assertTrue(resumed.frameAt(30_000).isRunning)
        assertSame(resumed, resumed.act(SessionAction.RESUME, 30_500, displayed = paused))
        val secondPause = resumed.act(SessionAction.PAUSE, 31_625)
        assertEquals(6_000L, secondPause.frameAt(60_000).remainingMillis)
        assertSame(secondPause, secondPause.act(SessionAction.RESUME, 60_000, displayed = paused))
        assertFalse(secondPause.frameAt(61_000).isRunning)
    }

    @Test
    fun aQueuedResumeCannotFollowAClearedReplacedOrRestoredMarker() {
        val paused = FocusSession(10).act(SessionAction.START, 0).markAndPause("p. 12", 1_125)
        val restored = checkNotNull(FocusSession.restore(paused.saveAt(2_000), 30_000))
        for (current in listOf(
            paused.clearMarker(),
            paused.markAndPause("p. 13", 2_000),
            paused.markAndPause("p. 12", 2_000),
            restored,
        )) {
            assertSame(current, current.act(SessionAction.RESUME, 35_000, displayed = paused))
            assertEquals(paused.frameAt(2_000), current.frameAt(35_000))
        }
        val fresh = restored.act(SessionAction.RESUME, 36_000, displayed = restored)
        assertEquals("p. 12", fresh.marker)
        assertEquals(7_875L, fresh.frameAt(37_000).remainingMillis)
    }

    @Test
    fun currentEditPausesAtSubmissionAndCanReplaceAMarkerWhilePaused() {
        val running = FocusSession(10).act(SessionAction.START, 500)
        val edit = MarkerEdit(running, MarkerDraft("  p. 5  "))
        assertTrue(edit.valid)
        val saved = edit.saveIfCurrent(running, edit.draft, 1_750, MarkerAction.MARK_AND_PAUSE)
        assertEquals("p. 5", saved.marker)
        assertEquals(8_750L, saved.frameAt(30_000).remainingMillis)
        assertEquals(SessionAction.RESUME, saved.actionAt(30_000))
        val replacement = MarkerEdit(saved, MarkerDraft("p. 6"))
        val changed = replacement.saveIfCurrent(saved, replacement.draft, 31_000, MarkerAction.SAVE)
        assertEquals("p. 6", changed.marker)
        assertEquals(saved.frameAt(31_000), changed.frameAt(31_000))
    }

    @Test
    fun delayedEditorInputCannotReappearAfterReset() {
        val running = FocusSession(30).act(SessionAction.START, 0)
        val before = MarkerDraft("line 3")
        val edit = MarkerEdit(running, before)
        val after = running.reset()
        val cleared = MarkerDraft()
        assertSame(cleared, edit.updateIfCurrent(after, cleared, "line 37", 300))
        val first = edit.updateIfCurrent(running, before, "line 37", 300)
        assertEquals("line 37", first.text)
        assertSame(first, edit.updateIfCurrent(running, first, "line 37", 310))
        assertEquals("line 371", edit.updateIfCurrent(running, first, "line 371", 320).text)
    }

    @Test
    fun queuedKeystrokesCannotChangeOrReviveAnExpiredDraft() {
        val running = FocusSession(10).act(SessionAction.START, 500)
        val before = MarkerDraft("line 3")
        val edit = MarkerEdit(running, before)
        val latest = edit.updateIfCurrent(running, before, "line 31", 10_499)
        assertEquals("line 31", latest.text)
        assertSame(latest, edit.updateIfCurrent(running, latest, "line 312", 10_500))
        val latestEdit = MarkerEdit(running, latest)
        val cleared = latestEdit.discardExpiredIfCurrent(running, latest, 10_501)
        assertEquals("", cleared.text)
        assertSame(cleared, latestEdit.updateIfCurrent(running, cleared, "line 312", 10_502))
    }

    @Test
    fun queuedSaveCannotUseAnEarlierDraftWithIdenticalText() {
        val running = FocusSession(30).act(SessionAction.START, 0)
        val earlier = MarkerDraft("p. 12")
        val retyped = MarkerDraft(earlier.text)
        val oldEdit = MarkerEdit(running, earlier)
        val freshEdit = MarkerEdit(running, retyped)
        assertSame(running, oldEdit.saveIfCurrent(running, retyped, 250, MarkerAction.MARK_AND_PAUSE))
        assertEquals("p. 12",
            freshEdit.saveIfCurrent(running, retyped, 500, MarkerAction.MARK_AND_PAUSE).marker)
    }

    @Test
    fun queuedSaveCannotSubmitNewTextOrInterruptAResumedSession() {
        val running = FocusSession(10).markAndPause("p. 1", 0).act(SessionAction.START, 0)
        val edit = MarkerEdit(running, MarkerDraft("p. 2"))
        assertSame(running, edit.saveIfCurrent(running, MarkerDraft("p. 3"), 200, MarkerAction.MARK_AND_PAUSE))
        val paused = running.act(SessionAction.PAUSE, 500)
        val resumed = paused.act(SessionAction.RESUME, 1_500)
        assertSame(paused, edit.saveIfCurrent(paused, edit.draft, 1_000, MarkerAction.MARK_AND_PAUSE))
        assertSame(resumed, edit.saveIfCurrent(resumed, edit.draft, 2_000, MarkerAction.MARK_AND_PAUSE))
        assertTrue(resumed.frameAt(2_000).isRunning)
        assertEquals("p. 1", resumed.marker)
    }

    @Test
    fun invalidOrExpiredEditCannotConsumeTheDraftOrChangeTheSavedCue() {
        val running = FocusSession(1).markAndPause("p. 4", 0).act(SessionAction.START, 0)
        for (text in listOf("", "  ", "a\nb", "x".repeat(41))) {
            val edit = MarkerEdit(running, MarkerDraft(text))
            assertFalse(edit.valid)
            assertSame(running, edit.saveIfCurrent(running, edit.draft, 750, MarkerAction.MARK_AND_PAUSE))
        }
        val valid = MarkerEdit(running, MarkerDraft("p. 5"))
        assertSame(running, valid.saveIfCurrent(running, valid.draft, 1_000, MarkerAction.MARK_AND_PAUSE))
        assertEquals("p. 4", running.marker)
        assertEquals("p. 5", valid.draft.text)
        assertTrue(running.frameAt(1_000).isFinished)
    }

    @Test
    fun markingPausesAtTheTapAndOneResumeExcludesTheWholeBreak() {
        val running = FocusSession(300).act(SessionAction.START, 1_000)
        val marked = running.markAndPause("  p. 12, line 3  ", 3_234)
        assertEquals("p. 12, line 3", marked.marker)
        assertEquals(297_766L, marked.frameAt(61_000).remainingMillis)
        assertEquals(SessionAction.RESUME, marked.actionAt(61_000))
        val resumed = marked.act(SessionAction.RESUME, 61_000)
        assertEquals(marked.marker, resumed.marker)
        assertTrue(resumed.frameAt(61_000).isRunning)
        assertEquals(1L, resumed.frameAt(358_765).remainingMillis)
        assertTrue(resumed.frameAt(358_766).isFinished)
    }

    @Test
    fun pausedAndRunningCuesSurviveWindowRecreation() {
        val marked = FocusSession(30).act(SessionAction.START, 0).markAndPause("§ 2", 1_500)
        val restored = checkNotNull(FocusSession.restore(marked.saveAt(2_000), 100_000))
        assertEquals("§ 2", restored.marker)
        assertEquals(marked.frameAt(1_500), restored.frameAt(100_000))
        val resumed = restored.act(SessionAction.RESUME, 101_000)
        val live = checkNotNull(FocusSession.restore(resumed.saveAt(102_000), 103_500))
        assertEquals("§ 2", live.marker)
        assertEquals(26_000L, live.frameAt(103_500).remainingMillis)
        assertEquals(SessionAction.PAUSE, live.actionAt(103_500))
    }

    @Test
    fun dismissingAnExpiredDraftKeepsTheSavedCueAndCannotAffectTheNextSession() {
        val running = FocusSession(2).saveMarker("line 3", 0).act(SessionAction.START, 500)
        val draft = MarkerDraft("line 6")
        val edit = MarkerEdit(running, draft)
        assertSame(draft, edit.discardExpiredIfCurrent(running, draft, 2_499))
        val discarded = edit.discardExpiredIfCurrent(running, draft, 2_500)
        assertEquals("", discarded.text)
        assertEquals("line 3", running.marker)
        assertEquals(SessionAction.RESTART, running.actionAt(2_500))

        val retyped = MarkerDraft(draft.text)
        assertSame(retyped, edit.discardExpiredIfCurrent(running, retyped, 2_501))
        val next = running.act(SessionAction.RESTART, 3_000)
        assertSame(draft, edit.discardExpiredIfCurrent(next, draft, 6_000))
    }

    @Test
    fun reopeningAndResumingCannotPromoteAnInterruptedDraft() {
        val saved = FocusSession(30).act(SessionAction.START, 0).markAndPause("Middle", 1_500)
        val abandoned = MarkerEdit(saved, MarkerDraft("Bottom"))
        assertTrue(abandoned.valid)

        val reopened = checkNotNull(FocusSession.restore(saved.saveAt(2_000), 100_000))
        assertSame(reopened, abandoned.saveIfCurrent(reopened, abandoned.draft, 100_500, MarkerAction.SAVE))
        assertEquals("Middle", reopened.marker)
        assertEquals(28_500L, reopened.frameAt(101_000).remainingMillis)
        val resumed = reopened.act(SessionAction.RESUME, 101_000)
        assertEquals("Middle", resumed.marker)
        assertEquals(27_500L, resumed.frameAt(102_000).remainingMillis)
    }

    @Test
    fun aPlainPauseCanResumeWithoutAReadingMarkerEvenAtZeroElapsedTime() {
        val paused = FocusSession().act(SessionAction.START, 0).act(SessionAction.PAUSE, 0)
        val saved = checkNotNull(FocusSession.restore(paused.saveAt(1_000), 5_000))
        assertEquals("", saved.marker)
        assertEquals(SessionAction.RESUME, saved.actionAt(5_000))
        val resumed = saved.act(SessionAction.RESUME, 5_000)
        assertEquals("24:59", resumed.frameAt(6_000).label)
        assertSame(resumed, resumed.act(SessionAction.RESUME, 6_500))
    }

    @Test
    fun replacementAndClearLeaveTheTimerAndRingUntouched() {
        val first = FocusSession(40).act(SessionAction.START, 0).markAndPause("Top", 4_123)
        val changed = first.markAndPause("Middle", 50_000)
        assertEquals("Middle", changed.marker)
        assertEquals(first.frameAt(4_123), changed.frameAt(50_000))
        val cleared = changed.clearMarker()
        assertEquals("", cleared.marker)
        assertEquals(changed.frameAt(50_000), cleared.frameAt(60_000))
        val running = changed.act(SessionAction.RESUME, 51_000)
        val unmarked = running.clearMarker()
        assertEquals(running.frameAt(52_500), unmarked.frameAt(52_500))
        assertTrue(unmarked.frameAt(52_500).isRunning)
    }

    @Test
    fun pastedPaddingDoesNotCountAgainstTheSavedMarkerLimit() {
        val exact = "📖".repeat(40)
        val draft = "  $exact  "
        val session = FocusSession().act(SessionAction.START, 0)
        assertTrue(MarkerEdit(session, MarkerDraft(draft)).valid)
        assertEquals(exact, session.saveMarker(draft, 1_000).marker)
        assertSame(session, session.saveMarker("  ${exact}x  ", 1_000))
        assertSame(session, session.saveMarker("\n$exact", 1_000))
    }

    @Test
    fun blankLookingOrBrokenUnicodeCuesCannotReplaceASavedMarker() {
        val marked = FocusSession(10).saveMarker("p. 12", 0).act(SessionAction.START, 0)
        for (unreadable in listOf("\u200B\u200D", "\u200F", "x\uD800", "\uDC00")) {
            assertSame(marked, marked.markAndPause(unreadable, 500))
            val recovered = checkNotNull(FocusSession.restore(
                listOf(FocusTimerState(10).start(0).saveAt(500), unreadable, true), 1_500,
            ))
            assertEquals("", recovered.marker)
            assertEquals(8_500L, recovered.frameAt(1_500).remainingMillis)
        }
        val family = "p. 12 👩‍👧"
        assertEquals(family, marked.saveMarker(family, 500).marker)
    }

    @Test
    fun invalidMarkersCannotPauseOrOverwriteAnExistingMark() {
        val marked = FocusSession().markAndPause("p. 7", 0)
        assertEquals(SessionAction.START, marked.actionAt(0))
        val running = marked.act(SessionAction.START, 500)
        for (raw in listOf("", "   ", "a\nb", "line\u0000two", "x".repeat(41))) {
            assertSame(running, running.markAndPause(raw, 1_500))
        }
        assertEquals("p. 7", running.marker)
        assertTrue(running.frameAt(1_500).isRunning)
        assertEquals("📖".repeat(40), running.markAndPause("📖".repeat(40), 1_500).marker)
    }

    @Test
    fun resetAndExplicitRestartClearOldMarksAndLateEventsNeverRestart() {
        val running = FocusSession(10).markAndPause("End", 0).act(SessionAction.START, 0)
        val reset = running.reset()
        assertEquals("", reset.marker)
        assertEquals("00:10", reset.frameAt(1_000).label)
        assertFalse(reset.frameAt(1_000).isRunning)
        assertSame(running, running.markAndPause("Too late", 10_000))
        assertSame(running, running.act(SessionAction.PAUSE, 10_001))
        assertSame(running, running.act(SessionAction.RESUME, 10_001))
        assertTrue(running.frameAt(10_001).isFinished)
        val fresh = running.act(SessionAction.RESTART, 11_000)
        assertEquals("", fresh.marker)
        assertEquals("00:10", fresh.frameAt(11_000).label)
        assertTrue(fresh.frameAt(11_000).isRunning)
    }

    @Test
    fun earlierTimerOnlyPayloadAndUnreadableMarkerNeverDiscardValidTime() {
        val old = FocusTimerState(10).start(500).pause(1_250).saveAt(1_600)
        val restored = checkNotNull(FocusSession.restore(old, 10_000))
        assertEquals(SessionAction.RESUME, restored.actionAt(10_000))
        assertEquals(9_250L, restored.frameAt(10_000).remainingMillis)
        assertEquals("", restored.marker)
        val malformed = checkNotNull(FocusSession.restore(listOf(old, "a\nb", true), 10_000))
        assertEquals("", malformed.marker)
        assertEquals(restored.frameAt(10_000), malformed.frameAt(10_000))
        assertNull(FocusSession.restore(emptyList<Any>(), 0))
        assertNull(FocusSession.restore("bad", 0))
    }
}
