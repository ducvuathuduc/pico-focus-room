package com.ducvuathuduc.picofocusroom

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.structuralEqualityPolicy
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

private enum class ClearAction(val confirmation: String, val cancel: String, val explanation: String) {
    RESET("Confirm reset", "Cancel reset", "Reset clears the timer and any saved or draft mark."),
    RESTART("Confirm start again", "Cancel start again", "Starting again clears any saved or draft mark."),
}

private class ClearOffer(val action: ClearAction, val session: FocusSession, val draft: MarkerDraft) {
    fun matches(current: FocusSession, draft: MarkerDraft) = session === current && this.draft === draft
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FocusRoom(modifier: Modifier = Modifier) {
    var session by rememberSaveable(stateSaver = FocusSessionSaver) { mutableStateOf(FocusSession()) }
    var frameTime by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    var draft by remember { mutableStateOf(MarkerDraft()) }
    var pendingClear by remember { mutableStateOf<ClearOffer?>(null) }
    val focus = LocalFocusManager.current
    val displayed = session
    val displayedDraft = draft
    val clearOffer = pendingClear?.takeIf { it.matches(displayed, displayedDraft) }

    fun clearCurrent(clearAction: ClearAction, now: Long) {
        val updated = when (clearAction) {
            ClearAction.RESET -> session.reset()
            ClearAction.RESTART -> session.act(SessionAction.RESTART, now)
        }
        pendingClear = null
        frameTime = now
        if (updated === session) return
        session = updated
        draft = MarkerDraft()
        focus.clearFocus()
    }
    // The clock updates the ring at 10 Hz; only changes in controls or the
    // displayed whole second should invalidate composition.
    val action by remember {
        derivedStateOf(structuralEqualityPolicy()) { session.actionAt(frameTime) }
    }
    val remainingSeconds by remember {
        derivedStateOf(structuralEqualityPolicy()) { session.frameAt(frameTime).remainingSeconds }
    }

    LaunchedEffect(action == SessionAction.PAUSE) {
        while (session.frameAt(frameTime).isRunning) {
            delay(100)
            // Wait for a display frame when the host suspends rendering in the background.
            withFrameNanos { frameTime = SystemClock.elapsedRealtime() }
        }
    }

    RoomPanels(modifier, timer = { panel ->
        Column(
            modifier = panel,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text("Pico Focus Room")
            Text(if (action == SessionAction.RESTART) "Session complete. Take a breath." else "Breathe in, breathe out. Focus.")
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(32.dp)) {
                Canvas(Modifier.widthIn(max = 320.dp).aspectRatio(1f)) {
                    val trackStroke = 10f
                    val cueStroke = 14f
                    val center = Offset(size.width / 2f, size.height / 2f)
                    if (size.minDimension > trackStroke) {
                        drawCircle(
                            color = Color(0xFF334155),
                            radius = (size.minDimension - trackStroke) / 2f,
                            center = center,
                            style = Stroke(width = trackStroke),
                        )
                    }
                    val elapsedSeconds = session.frameAt(frameTime).elapsedMillis / 1_000f
                    val radius = breathingRingRadius(size.minDimension, cueStroke, elapsedSeconds)
                    if (radius > 0f) {
                        drawCircle(color = Color(0xFF38BDF8), radius = radius, center = center, style = Stroke(width = cueStroke))
                    }
                }
                Text(timerLabel(remainingSeconds))
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (clearOffer == null) {
                    Button(onClick = {
                        val now = SystemClock.elapsedRealtime()
                        if (action == SessionAction.RESTART) {
                            if (session === displayed && draft === displayedDraft &&
                                pendingClear?.matches(session, draft) != true &&
                                session.actionAt(now) == SessionAction.RESTART
                            ) {
                                if (session.marker.isEmpty() && draft.text.isEmpty()) clearCurrent(ClearAction.RESTART, now)
                                else pendingClear = ClearOffer(ClearAction.RESTART, session, draft)
                            }
                        } else if (pendingClear?.matches(session, draft) != true) {
                            val updated = session.act(action, now, displayed)
                            if (updated !== session) {
                                session = updated
                                focus.clearFocus()
                            }
                        }
                        frameTime = now
                    }) { Text(action.label) }
                    Button(onClick = {
                        if (session === displayed && draft === displayedDraft &&
                            pendingClear?.matches(session, draft) != true
                        ) {
                            if (session.marker.isEmpty() && draft.text.isEmpty()) {
                                clearCurrent(ClearAction.RESET, SystemClock.elapsedRealtime())
                            } else pendingClear = ClearOffer(ClearAction.RESET, session, draft)
                        }
                    }) { Text("Reset") }
                } else {
                    Button(onClick = {
                        if (pendingClear === clearOffer && clearOffer.matches(session, draft)) {
                            clearCurrent(clearOffer.action, SystemClock.elapsedRealtime())
                        }
                    }) { Text(clearOffer.action.confirmation) }
                    Button(onClick = {
                        if (pendingClear === clearOffer) pendingClear = null
                    }) { Text(clearOffer.action.cancel) }
                }
            }
            if (clearOffer != null) Text(clearOffer.action.explanation)
        }
    }) { panel ->
        val edit = remember(session, draft) { MarkerEdit(session, draft) }
        ReturnRail(
            modifier = panel,
            edit = edit,
            action = action,
            onEdit = { draft = edit.updateIfCurrent(session, draft, it, SystemClock.elapsedRealtime()) },
            onSave = { markerAction ->
                val now = SystemClock.elapsedRealtime()
                val updated = edit.saveIfCurrent(session, draft, now, markerAction)
                if (updated !== session) {
                    session = updated
                    draft = MarkerDraft()
                    focus.clearFocus()
                }
                frameTime = now
            },
            onClear = { session = session.clearMarker(displayed) },
            onDiscardExpiredDraft = {
                val cleared = edit.discardExpiredIfCurrent(session, draft, SystemClock.elapsedRealtime())
                if (cleared !== draft) {
                    draft = cleared
                    focus.clearFocus()
                }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoomPanels(
    modifier: Modifier,
    timer: @Composable (Modifier) -> Unit,
    rail: @Composable (Modifier) -> Unit,
) {
    BoxWithConstraints(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        val gap = 24.dp
        val railWidth = 328.dp
        // Reserve the 320 dp ring and its 32 dp padding on each side before sharing a row.
        val available = maxWidth - railWidth - gap
        val timerWidth = if (available >= 384.dp) available else maxWidth
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            timer(Modifier.width(timerWidth).align(Alignment.CenterVertically))
            rail(Modifier.width(railWidth).align(Alignment.CenterVertically))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReturnRail(
    modifier: Modifier,
    edit: MarkerEdit,
    action: SessionAction,
    onEdit: (String) -> Unit,
    onSave: (MarkerAction) -> Unit,
    onClear: () -> Unit,
    onDiscardExpiredDraft: () -> Unit,
) {
    val finished = action == SessionAction.RESTART
    val running = action == SessionAction.PAUSE
    if (finished && edit.marker.isEmpty() && edit.draft.text.isEmpty()) return
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Return Rail")
        if (edit.marker.isNotEmpty()) Text("Saved mark: ${edit.marker}")
        if (!finished || edit.draft.text.isNotEmpty()) {
            val label = if (finished) "Unsaved draft: page or line" else "Draft mark: page or line"
            val problem = if (!finished && edit.draft.text.isNotEmpty() && !edit.valid) {
                "Use one line, 1–${FocusSession.MAX_MARKER_LENGTH} characters."
            } else null
            // The field exposes the same label to accessibility services.
            Text(label, modifier = Modifier.clearAndSetSemantics { })
            TextField(
                value = edit.draft.text,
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
                    if (!finished && edit.valid) {
                        onSave(if (running) MarkerAction.MARK_AND_PAUSE else MarkerAction.SAVE)
                    }
                }),
            )
            if (problem != null) Text(problem)
            if (finished) {
                Text("Session ended. Draft not saved.")
                Button(onClick = onDiscardExpiredDraft, modifier = Modifier.fillMaxWidth()) {
                    Text("Discard draft")
                }
            } else {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (running) {
                        Button(
                            onClick = { onSave(MarkerAction.MARK_AND_PAUSE) },
                            enabled = edit.valid,
                        ) { Text(MarkerAction.MARK_AND_PAUSE.label) }
                    }
                    Button(
                        onClick = { onSave(MarkerAction.SAVE) },
                        enabled = edit.valid,
                        modifier = if (running) Modifier else Modifier.fillMaxWidth(),
                    ) { Text(MarkerAction.SAVE.label) }
                }
            }
        }
        if (edit.marker.isNotEmpty()) {
            Button(onClick = onClear, modifier = Modifier.fillMaxWidth()) { Text("Clear saved mark") }
        }
    }
}
