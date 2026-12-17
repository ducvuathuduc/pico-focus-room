package com.ducvuathuduc.picofocusroom

private const val MILLIS_PER_SECOND = 1_000L

/** Immutable timer state. All timestamps must come from the same monotonic clock. */
internal class FocusTimerState private constructor(
    private val totalSeconds: Int,
    private val remainingAtStartMillis: Long,
    private val runningSinceMillis: Long?,
) {
    constructor(totalSeconds: Int = DEFAULT_SECONDS) :
        this(totalSeconds, totalSeconds * MILLIS_PER_SECOND, null)

    init {
        require(totalSeconds > 0)
    }

    private val durationMillis: Long get() = totalSeconds * MILLIS_PER_SECOND

    fun frameAt(nowMillis: Long): FocusTimerFrame {
        val remainingMillis = remainingAt(nowMillis)
        return FocusTimerFrame(
            remainingMillis = remainingMillis,
            elapsedMillis = durationMillis - remainingMillis,
            isRunning = runningSinceMillis != null && remainingMillis > 0,
        )
    }

    fun start(nowMillis: Long): FocusTimerState {
        val remainingMillis = remainingAt(nowMillis)
        return when {
            remainingMillis == 0L -> FocusTimerState(totalSeconds, durationMillis, nowMillis)
            runningSinceMillis != null -> this
            else -> FocusTimerState(totalSeconds, remainingMillis, nowMillis)
        }
    }

    fun pause(nowMillis: Long): FocusTimerState =
        if (runningSinceMillis == null) this
        else FocusTimerState(totalSeconds, remainingAt(nowMillis), null)

    fun reset(): FocusTimerState = FocusTimerState(totalSeconds)

    /** Saved-state payload: duration, exact remainder, and a running clock sample or PAUSED. */
    fun saveAt(nowMillis: Long): LongArray {
        val frame = frameAt(nowMillis)
        return longArrayOf(
            totalSeconds.toLong(),
            frame.remainingMillis,
            if (frame.isRunning) nowMillis else PAUSED,
        )
    }

    private fun remainingAt(nowMillis: Long): Long {
        val started = runningSinceMillis ?: return remainingAtStartMillis
        val elapsed = (nowMillis - started).coerceAtLeast(0L)
        return (remainingAtStartMillis - elapsed).coerceAtLeast(0L)
    }

    companion object {
        const val DEFAULT_SECONDS = 25 * 60
        private const val PAUSED = -1L

        // A saved running sample still proves the timer started after a clock rollback.
        fun wasRunningWhenSaved(saved: LongArray): Boolean = (saved.getOrNull(2) ?: PAUSED) > PAUSED

        fun restore(saved: LongArray, nowMillis: Long): FocusTimerState? {
            if (saved.size != 3) return null
            val (seconds, remaining, sampledAt) = saved
            if (seconds !in 1L..Int.MAX_VALUE.toLong()) return null
            if (remaining !in 0L..seconds * MILLIS_PER_SECOND || sampledAt < PAUSED) return null

            // An earlier monotonic reading cannot measure the gap. Keep the saved time paused.
            val since = sampledAt.takeIf { it in 0L..nowMillis && remaining > 0L }
            return FocusTimerState(seconds.toInt(), remaining, since)
        }
    }
}

internal data class FocusTimerFrame(
    val remainingMillis: Long,
    val elapsedMillis: Long,
    val isRunning: Boolean,
) {
    val isFinished: Boolean get() = remainingMillis == 0L
    val progress: Float
        get() = if (isFinished) 1f else elapsedMillis.toFloat() / (elapsedMillis + remainingMillis)
    val remainingSeconds: Long
        get() = (remainingMillis + MILLIS_PER_SECOND - 1) / MILLIS_PER_SECOND
    val label: String get() = timerLabel(remainingSeconds)
}

internal fun timerLabel(remainingSeconds: Long): String =
    "%02d:%02d".format(remainingSeconds / 60, remainingSeconds % 60)

private const val MIN_BREATHING_SCALE = 0.85f
private const val MAX_BREATHING_SCALE = 1.15f

internal fun breathingRingRadius(diameter: Float, strokeWidth: Float, elapsedSeconds: Float): Float =
    ((diameter - strokeWidth).coerceAtLeast(0f) / 2f) *
        (breathingScale(elapsedSeconds) / MAX_BREATHING_SCALE)

/** Breathing-ring cue: 4s in, 4s out, matching the original room. */
fun breathingScale(elapsedSeconds: Float): Float {
    val phase = (elapsedSeconds % 8f) / 8f
    val wave = if (phase < 0.5f) phase * 2f else (1f - phase) * 2f
    return MIN_BREATHING_SCALE + wave * (MAX_BREATHING_SCALE - MIN_BREATHING_SCALE)
}
