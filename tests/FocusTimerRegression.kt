package com.ducvuathuduc.picofocusroom

fun main() {
    val cases = listOf(
        "default starts paused at 25:00" to {
            val frame = FocusTimerState().frameAt(8_000)
            check(frame.label == "25:00" && !frame.isRunning && !frame.isFinished)
        },
        "one callback after a 2.5-second stall catches up" to {
            val frame = FocusTimerState(5).start(1_000).frameAt(3_500)
            check(frame.label == "00:03")
            check(frame.remainingMillis == 2_500L && frame.elapsedMillis == 2_500L)
        },
        "pause samples the action time even without a recent UI frame" to {
            val paused = FocusTimerState(5).start(1_000).pause(3_250)
            val frame = paused.frameAt(50_000)
            check(frame.remainingMillis == 2_750L && !frame.isRunning)
        },
        "resume retains a fractional second and excludes paused time" to {
            val resumed = FocusTimerState(5).start(1_000).pause(3_250).start(10_000)
            check(resumed.frameAt(12_749).remainingMillis == 1L)
            check(resumed.frameAt(12_750).isFinished)
        },
        "completion is exact and cannot go negative" to {
            val timer = FocusTimerState(5).start(1_000)
            check(timer.frameAt(5_999).label == "00:01")
            for (time in listOf(6_000L, 100_000L)) {
                val frame = timer.frameAt(time)
                check(frame.label == "00:00" && frame.isFinished && !frame.isRunning)
            }
        },
        "start after completion starts a fresh configured session" to {
            val restarted = FocusTimerState(5).start(1_000).start(6_100)
            check(restarted.frameAt(6_100).label == "00:05")
            check(restarted.frameAt(6_100).isRunning)
        },
        "pause at a stale running frame never restarts a finished session" to {
            val timer = FocusTimerState(5).start(1_000)
            check(timer.frameAt(5_950).isRunning)
            val frame = timer.pause(6_010).frameAt(6_010)
            check(frame.isFinished && !frame.isRunning)
        },
        "a second start does not shift an active session's finish time" to {
            val timer = FocusTimerState(5).start(1_000).start(3_800)
            check(timer.frameAt(6_000).isFinished)
        },
        "reset restores the configured duration and zero elapsed time" to {
            val frame = FocusTimerState(5).start(1_000).reset().frameAt(6_100)
            check(frame.label == "00:05" && !frame.isRunning && frame.elapsedMillis == 0L)
        },
        "irregular and duplicate display frames do not change the countdown" to {
            val timer = FocusTimerState(25).start(1_000)
            var now = 1_000L
            for (i in 0 until 2_000) {
                now += if (i % 5 == 0) 0 else (i % 39).toLong()
                val frame = timer.frameAt(now)
                check(frame.remainingMillis == (26_000L - now).coerceAtLeast(0))
                check(frame.elapsedMillis == (now - 1_000).coerceAtMost(25_000))
                check(frame.isRunning == (now < 26_000L))
            }
        },
        "the breathing cue retains its eight-second phase across pause" to {
            val elapsed = FocusTimerState(25).start(1_000).pause(5_000).frameAt(9_000).elapsedMillis
            check(elapsed == 4_000L)
            check(breathingScale(elapsed / 1_000f) > breathingScale(0f))
            check(breathingScale(0f) == breathingScale(8f))
        },
        "invalid configured durations are rejected" to {
            check(runCatching { FocusTimerState(0) }.exceptionOrNull() is IllegalArgumentException)
        },
    )
    for ((name, test) in cases) {
        try {
            test()
        } catch (failure: IllegalStateException) {
            throw IllegalStateException("FAIL: $name", failure)
        }
        println("PASS: $name")
    }
    println("PASS: ${cases.size}/${cases.size} timer checks")
}
