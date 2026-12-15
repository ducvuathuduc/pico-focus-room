package com.ducvuathuduc.picofocusroom

/** Pure timer state for the 25-minute focus session, ported from the WebXR prototype. */
data class FocusTimerState(
    val totalSeconds: Int = DEFAULT_SECONDS,
    val remainingSeconds: Int = DEFAULT_SECONDS,
    val isRunning: Boolean = false,
) {
    val isFinished: Boolean get() = remainingSeconds == 0
    val progress: Float get() = if (totalSeconds == 0) 1f else 1f - remainingSeconds.toFloat() / totalSeconds
    val label: String get() = "%02d:%02d".format(remainingSeconds / 60, remainingSeconds % 60)

    fun toggle(): FocusTimerState =
        if (isFinished) copy(remainingSeconds = totalSeconds, isRunning = true)
        else copy(isRunning = !isRunning)

    fun tick(): FocusTimerState =
        if (!isRunning || isFinished) this
        else copy(remainingSeconds = remainingSeconds - 1, isRunning = remainingSeconds > 1)

    fun reset(): FocusTimerState = FocusTimerState(totalSeconds = totalSeconds)

    companion object { const val DEFAULT_SECONDS = 25 * 60 }
}

/** Breathing-ring cue: 4s in, 4s out, matching the original room. */
fun breathingScale(elapsedSeconds: Float): Float {
    val phase = (elapsedSeconds % 8f) / 8f
    val wave = if (phase < 0.5f) phase * 2f else (1f - phase) * 2f
    return 0.85f + wave * 0.3f
}
