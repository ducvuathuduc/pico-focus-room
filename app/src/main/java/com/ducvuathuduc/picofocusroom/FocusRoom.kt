package com.ducvuathuduc.picofocusroom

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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.Text
import kotlinx.coroutines.delay

/**
 * Pico Focus Room on the PICO Spatial SDK (Kotlin, PICO OS 6).
 * A calm spatial window with a breathing ring and a 25-minute focus timer
 * with start/pause and reset, ported from the original WebXR prototype.
 */
@Composable
fun FocusRoom(modifier: Modifier = Modifier) {
    var timer by remember { mutableStateOf(FocusTimerState()) }
    var elapsed by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(timer.isRunning) {
        while (timer.isRunning) {
            delay(100)
            elapsed += 0.1f
            if (elapsed >= 1f) {
                elapsed %= 1f
                timer = timer.tick()
            }
        }
    }

    Column(
        modifier = modifier.fillMaxSize().padding(48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("Pico Focus Room")
        Text(if (timer.isFinished) "Session complete. Take a breath." else "Breathe in, breathe out. Focus.")
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(32.dp)) {
            Canvas(Modifier.size(320.dp)) {
                val radius = size.minDimension / 2f * breathingScale(elapsed + (FocusTimerState.DEFAULT_SECONDS - timer.remainingSeconds))
                drawCircle(color = Color(0xFF334155), radius = size.minDimension / 2f, center = Offset(size.width / 2, size.height / 2), style = Stroke(width = 10f))
                drawCircle(color = Color(0xFF38BDF8), radius = radius, center = Offset(size.width / 2, size.height / 2), style = Stroke(width = 14f))
            }
            Text(timer.label)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Button(onClick = { timer = timer.toggle() }) {
                Text(if (timer.isRunning) "Pause" else if (timer.isFinished) "Start again" else "Start")
            }
            Button(onClick = { timer = timer.reset(); elapsed = 0f }) { Text("Reset") }
        }
    }
}
