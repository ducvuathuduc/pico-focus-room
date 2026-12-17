package com.ducvuathuduc.picofocusroom

internal enum class SessionAction(val label: String) {
    START("Start"), PAUSE("Pause"), RESUME("Resume"), RESTART("Start again"),
}

internal enum class MarkerAction(val label: String) {
    MARK_AND_PAUSE("Mark & pause"), SAVE("Save mark"),
}

/** A marker belongs to one session. Draft text stays in the editor until explicitly saved. */
internal class FocusSession private constructor(
    private val timer: FocusTimerState,
    val marker: String,
    private val started: Boolean,
) {
    constructor(totalSeconds: Int = FocusTimerState.DEFAULT_SECONDS) :
        this(FocusTimerState(totalSeconds), "", false)

    fun frameAt(nowMillis: Long) = timer.frameAt(nowMillis)

    fun actionAt(nowMillis: Long): SessionAction {
        val frame = frameAt(nowMillis)
        return when {
            frame.isFinished -> SessionAction.RESTART
            frame.isRunning -> SessionAction.PAUSE
            started -> SessionAction.RESUME
            else -> SessionAction.START
        }
    }

    fun act(action: SessionAction, nowMillis: Long, displayed: FocusSession = this): FocusSession {
        // The same label can return after a new pause or a change of marker.
        if (this !== displayed || action != actionAt(nowMillis)) return this
        return when (action) {
            SessionAction.PAUSE -> FocusSession(timer.pause(nowMillis), marker, true)
            SessionAction.RESTART -> FocusSession(timer.start(nowMillis), "", true)
            SessionAction.START, SessionAction.RESUME -> FocusSession(timer.start(nowMillis), marker, true)
        }
    }

    fun saveMarker(input: String, nowMillis: Long): FocusSession {
        if (!isValidMarker(input) || frameAt(nowMillis).isFinished) return this
        return FocusSession(timer, input.trim(), started)
    }

    fun markAndPause(input: String, nowMillis: Long): FocusSession {
        val saved = saveMarker(input, nowMillis)
        if (saved === this) return this
        return saved.act(SessionAction.PAUSE, nowMillis)
    }

    fun clearMarker(displayed: FocusSession = this): FocusSession =
        if (this !== displayed || marker.isEmpty()) this
        else FocusSession(timer, "", started)
    fun reset(displayed: FocusSession = this): FocusSession =
        if (this !== displayed) this
        else FocusSession(timer.reset(), "", false)

    fun saveAt(nowMillis: Long) = arrayListOf<Any>(timer.saveAt(nowMillis), marker, started)

    companion object {
        const val MAX_MARKER_LENGTH = 40

        fun isValidMarker(input: String): Boolean {
            // Reject line breaks in the original paste, even if trim() would hide them.
            val text = input.trim()
            if (text.isEmpty() || text.codePointCount(0, text.length) > MAX_MARKER_LENGTH ||
                input.any { it.isISOControl() || it == '\u2028' || it == '\u2029' }
            ) return false
            var hasVisibleContent = false
            var index = 0
            while (index < text.length) {
                val point = text.codePointAt(index)
                val kind = Character.getType(point)
                // Unpaired surrogate halves can survive a paste or an old saved payload.
                if (kind == Character.SURROGATE.toInt()) return false
                if (kind != Character.FORMAT.toInt() && !Character.isWhitespace(point) &&
                    !Character.isSpaceChar(point)
                ) hasVisibleContent = true
                index += Character.charCount(point)
            }
            return hasVisibleContent
        }

        fun restore(saved: Any, nowMillis: Long): FocusSession? {
            // Earlier versions saved only the three timer values.
            val fields = saved as? List<*>
            val snapshot = saved as? LongArray ?: (fields?.firstOrNull() as? LongArray) ?: return null
            val timer = FocusTimerState.restore(snapshot, nowMillis) ?: return null
            val text = (fields?.getOrNull(1) as? String).orEmpty()
            val marker = if (isValidMarker(text)) text.trim() else ""
            val frame = timer.frameAt(nowMillis)
            val started = FocusTimerState.wasRunningWhenSaved(snapshot) ||
                frame.elapsedMillis > 0L || fields?.getOrNull(2) == true
            return FocusSession(timer, marker, started)
        }
    }
}

/** One editor revision; equal text does not revive a callback from an earlier edit. */
internal class MarkerDraft(val text: String = "")

/** Bind editor actions to the session and draft revision that enabled them. */
internal class MarkerEdit(private val shown: FocusSession, val draft: MarkerDraft) {
    val marker = shown.marker
    val valid = FocusSession.isValidMarker(draft.text)

    // One rendered editor may deliver multiple keystrokes before recomposition.
    fun updateIfCurrent(
        session: FocusSession,
        currentDraft: MarkerDraft,
        text: String,
        nowMillis: Long,
    ): MarkerDraft =
        if (session === shown && currentDraft.text != text && !session.frameAt(nowMillis).isFinished) {
            MarkerDraft(text)
        } else currentDraft

    fun discardExpiredIfCurrent(
        session: FocusSession,
        currentDraft: MarkerDraft,
        nowMillis: Long,
    ): MarkerDraft =
        if (session === shown && draft === currentDraft &&
            draft.text.isNotEmpty() && session.frameAt(nowMillis).isFinished
        ) MarkerDraft() else currentDraft

    fun saveIfCurrent(
        session: FocusSession,
        currentDraft: MarkerDraft,
        nowMillis: Long,
        action: MarkerAction,
    ): FocusSession {
        if (session !== shown || draft !== currentDraft) return session
        return when (action) {
            MarkerAction.SAVE -> session.saveMarker(draft.text, nowMillis)
            MarkerAction.MARK_AND_PAUSE -> session.markAndPause(draft.text, nowMillis)
        }
    }
}
