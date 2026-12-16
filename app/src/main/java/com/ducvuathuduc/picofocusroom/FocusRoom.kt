package com.ducvuathuduc.picofocusroom

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.Text
import kotlinx.coroutines.delay

private val FocusTimerSaver = Saver<FocusTimerState, LongArray>(
    save = { it.saveAt(SystemClock.elapsedRealtime()) },
    restore = { FocusTimerState.restore(it, SystemClock.elapsedRealtime()) },
)

/**
 * Pico Focus Room on the PICO Spatial SDK (Kotlin, PICO OS 6).
 * A calm spatial window with a breathing ring and a 25-minute focus timer
 * with start/pause and reset, ported from the original WebXR prototype.
 */
@Composable
fun FocusRoom(modifier: Modifier = Modifier) {
    var timer by rememberSaveable(stateSaver = FocusTimerSaver) { mutableStateOf(FocusTimerState()) }
    var frameTime by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    val frame = timer.frameAt(frameTime)

    LaunchedEffect(frame.isRunning) {
        while (timer.frameAt(frameTime).isRunning) {
            delay(100)
            // Wait for a display frame when the host suspends rendering in the background.
            withFrameNanos { frameTime = SystemClock.elapsedRealtime() }
        }
    }

    Column(
        modifier = modifier.fillMaxSize().padding(48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("Pico Focus Room")
        Text(if (frame.isFinished) "Session complete. Take a breath." else "Breathe in, breathe out. Focus.")
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(32.dp)) {
            Canvas(Modifier.size(320.dp)) {
                val radius = size.minDimension / 2f * breathingScale(frame.elapsedMillis / 1_000f)
                drawCircle(color = Color(0xFF334155), radius = size.minDimension / 2f, center = Offset(size.width / 2, size.height / 2), style = Stroke(width = 10f))
                drawCircle(color = Color(0xFF38BDF8), radius = radius, center = Offset(size.width / 2, size.height / 2), style = Stroke(width = 14f))
            }
            Text(frame.label)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Button(onClick = {
                val now = SystemClock.elapsedRealtime()
                timer = if (frame.isRunning) timer.pause(now) else timer.start(now)
                frameTime = now
            }) {
                Text(if (frame.isRunning) "Pause" else if (frame.isFinished) "Start again" else "Start")
            }
            Button(onClick = { timer = timer.reset() }) { Text("Reset") }
        }
    }
}
