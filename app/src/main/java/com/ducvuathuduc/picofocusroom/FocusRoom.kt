package com.ducvuathuduc.picofocusroom

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.TextField
import kotlinx.coroutines.delay

private val FocusSessionSaver = Saver<FocusSession, Any>(
    save = { it.saveAt(SystemClock.elapsedRealtime()) },
    restore = { FocusSession.restore(it, SystemClock.elapsedRealtime()) },
)

@Composable
fun FocusRoom(modifier: Modifier = Modifier) {
    var session by rememberSaveable(stateSaver = FocusSessionSaver) { mutableStateOf(FocusSession()) }
    var frameTime by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    var draft by remember { mutableStateOf("") }
    val focus = LocalFocusManager.current
    val frame = session.frameAt(frameTime)
    val action = session.actionAt(frameTime)

    LaunchedEffect(frame.isRunning) {
        while (session.frameAt(frameTime).isRunning) {
            delay(100)
            // Wait for a display frame when the host suspends rendering in the background.
            withFrameNanos { frameTime = SystemClock.elapsedRealtime() }
        }
    }

    Row(
        modifier = modifier.fillMaxSize().padding(32.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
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
                    val updated = session.act(action, now)
                    if (updated !== session) {
                        session = updated
                        if (action == SessionAction.RESTART) draft = ""
                        focus.clearFocus()
                    }
                    frameTime = now
                }) { Text(action.label) }
                Button(onClick = {
                    session = session.reset()
                    draft = ""
                    focus.clearFocus()
                }) { Text("Reset") }
            }
        }

        val edit = remember(session, draft) { MarkerEdit(session, draft) }
        ReturnRail(
            edit = edit,
            action = action,
            onEdit = { draft = it },
            onSave = {
                val now = SystemClock.elapsedRealtime()
                val updated = edit.saveIfCurrent(session, draft, now)
                if (updated !== session) {
                    session = updated
                    draft = ""
                    focus.clearFocus()
                }
                frameTime = now
            },
            onClear = { session = session.clearMarker() },
        )
    }
}

@Composable
private fun ReturnRail(
    edit: MarkerEdit,
    action: SessionAction,
    onEdit: (String) -> Unit,
    onSave: () -> Unit,
    onClear: () -> Unit,
) {
    val finished = action == SessionAction.RESTART
    if (finished && edit.marker.isEmpty() && edit.draft.isEmpty()) return
    Column(
        modifier = Modifier.width(328.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Return Rail")
        if (edit.marker.isNotEmpty()) Text("Return to ${edit.marker}")
        if (!finished || edit.draft.isNotEmpty()) {
            val label = "Page or line"
            val problem = if (!finished && edit.draft.isNotEmpty() && !edit.valid) {
                "Use one line, 1–${FocusSession.MAX_MARKER_LENGTH} characters."
            } else null
            // The field exposes the same label to accessibility services.
            Text(label, modifier = Modifier.clearAndSetSemantics { })
            TextField(
                value = edit.draft,
                onValueChange = onEdit,
                modifier = Modifier.fillMaxWidth().semantics {
                    contentDescription = label
                    if (problem != null) error(problem)
                },
                placeholder = { Text("Up to ${FocusSession.MAX_MARKER_LENGTH} characters") },
                singleLine = true,
                readOnly = finished,
                clearable = !finished,
                isError = problem != null,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    if (!finished && edit.valid) onSave()
                }),
            )
            if (problem != null) Text(problem)
            if (finished) {
                Text("Session ended. Draft not saved.")
            } else {
                Button(onClick = onSave, enabled = edit.valid, modifier = Modifier.fillMaxWidth()) {
                    Text(if (action == SessionAction.PAUSE) "Mark & pause" else "Save mark")
                }
            }
        }
        if (edit.marker.isNotEmpty()) {
            Button(onClick = onClear, modifier = Modifier.fillMaxWidth()) { Text("Clear") }
        }
    }
}
