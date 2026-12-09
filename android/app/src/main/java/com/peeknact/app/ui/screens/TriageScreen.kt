package com.peeknact.app.ui.screens

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.peeknact.app.data.ActionCatalog
import com.peeknact.app.data.ActionId
import com.peeknact.app.data.ActionSource
import com.peeknact.app.data.ItemState
import com.peeknact.app.data.PeekItem
import com.peeknact.app.data.PeekRepository
import com.peeknact.app.data.PeekSettings
import com.peeknact.app.data.UndoRecord
import com.peeknact.app.study.StudyLog
import com.peeknact.app.ui.AppController
import com.peeknact.app.ui.components.PeekCardContent
import com.peeknact.app.ui.components.PeekMode
import com.peeknact.app.ui.theme.Positive
import kotlinx.coroutines.launch
import kotlin.math.abs

enum class DecisionKind { ACTED, SKIPPED, OPENED }

data class Decision(val itemId: String, val kind: DecisionKind, val action: ActionId?, val record: UndoRecord?)

/** One pass through every pending notification. */
class TriageSession(val deck: List<String>) {
    var index by mutableIntStateOf(0)
    val decisions = mutableStateListOf<Decision>()
    val startedAt = SystemClock.elapsedRealtime()
    var finishedAt by mutableStateOf(0L)
    val done: Boolean get() = index >= deck.size
}

@Composable
fun TriageScreen(c: AppController) {
    val items by PeekRepository.items.collectAsState()
    val live by PeekRepository.live.collectAsState()
    val settings by PeekSettings.state.collectAsState()
    val session = remember {
        c.triage ?: TriageSession((items.filter { it.state == ItemState.ACTIVE } + if (StudyLog.condition == null) live else emptyList()).map { it.id })
            .also { c.triage = it }
    }
    fun close() { c.back() }
    fun lookup(id: String): PeekItem? = items.firstOrNull { it.id == id } ?: live.firstOrNull { it.id == id }

    fun advance(d: Decision) {
        session.decisions += d
        session.index++
        if (session.done) session.finishedAt = SystemClock.elapsedRealtime()
    }

    fun decide(item: PeekItem, action: ActionId, input: String?) {
        val record = c.act(item, action, input, ActionSource.TRIAGE, offerUndo = false)
        advance(Decision(item.id, DecisionKind.ACTED, action, record))
    }

    fun undo() {
        val last = session.decisions.removeLastOrNull() ?: return
        if (last.kind == DecisionKind.ACTED) {
            last.record?.let { PeekRepository.undo(it) }
            StudyLog.undo(last.itemId)
        }
        session.index = (session.index - 1).coerceAtLeast(0)
        session.finishedAt = 0L
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { close() }) { Icon(Icons.Rounded.Close, "Close deck") }
            Column(Modifier.weight(1f)) {
                Text("Triage Deck", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (session.done) "Done" else "${session.index + 1} of ${session.deck.size}",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = { undo() }, enabled = session.decisions.isNotEmpty()) { Icon(Icons.AutoMirrored.Rounded.Undo, "Undo last") }
        }
        LinearProgressIndicator(
            progress = { if (session.deck.isEmpty()) 1f else session.index.toFloat() / session.deck.size },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(4.dp),
            strokeCap = androidx.compose.ui.graphics.StrokeCap.Round,
        )

        if (session.done) {
            TriageSummary(session) { close() }
            return@Column
        }

        val current = lookup(session.deck[session.index])
        if (current == null) {
            androidx.compose.runtime.LaunchedEffect(session.index) { session.index++ }
            return@Column
        }
        val top = if (current.isLive) ActionId.SYSTEM_DISMISS else settings.topAction(current.category)
        val topLabel = top?.let { ActionCatalog.spec(it).label } ?: "Done"

        val scope = rememberCoroutineScope()
        val offset = remember(current.id) { Animatable(0f) }
        val density = LocalDensity.current

        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
            val widthPx = with(density) { maxWidth.toPx() }
            val threshold = widthPx * 0.28f

            // Peek of the next two cards behind
            for (depth in 2 downTo 1) {
                val nextId = session.deck.getOrNull(session.index + depth) ?: continue
                val next = lookup(nextId) ?: continue
                Surface(
                    shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxSize().graphicsLayer {
                        val s = 1f - 0.05f * depth
                        scaleX = s; scaleY = s; translationY = 22.dp.toPx() * depth
                    }.alpha(1f - 0.25f * depth),
                ) { Box(Modifier.padding(20.dp)) { Text(next.title, style = MaterialTheme.typography.titleSmall) } }
            }

            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationX = offset.value
                        rotationZ = offset.value / 45f
                    }
                    .pointerInput(current.id) {
                        detectHorizontalDragGestures(
                            onHorizontalDrag = { ch, dx -> ch.consume(); scope.launch { offset.snapTo(offset.value + dx) } },
                            onDragEnd = {
                                when {
                                    offset.value > threshold && top != null -> swipe(true, scope, offset, current, top, ::decide, ::advance)
                                    offset.value < -threshold -> swipe(false, scope, offset, current, top, ::decide, ::advance)
                                    else -> scope.launch { offset.animateTo(0f, spring()) }
                                }
                            },
                            onDragCancel = { scope.launch { offset.animateTo(0f, spring()) } },
                        )
                    },
            ) {
                Box {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 20.dp)) {
                        PeekCardContent(
                            item = current,
                            mode = PeekMode.FULL,
                            actions = c.actionsFor(current),
                            showChips = settings.showChips && StudyLog.condition == null,
                            undoSeconds = settings.undoSeconds,
                            onAction = { a, input -> decide(current, a, input) },
                            onSystemAction = { sa, reply ->
                                c.systemAct(current, sa, reply); advance(Decision(current.id, DecisionKind.ACTED, null, null))
                            },
                            onChip = { c.chip(current, it) },
                            onOpenApp = { advance(Decision(current.id, DecisionKind.OPENED, null, null)); c.openApp(current) },
                        )
                    }
                    SwipeStamp(text = topLabel.uppercase(), color = Positive, alpha = (offset.value / threshold).coerceIn(0f, 1f),
                        modifier = Modifier.align(Alignment.TopStart).padding(20.dp))
                    SwipeStamp(text = "SKIP", color = MaterialTheme.colorScheme.onSurfaceVariant, alpha = (-offset.value / threshold).coerceIn(0f, 1f),
                        modifier = Modifier.align(Alignment.TopEnd).padding(20.dp))
                }
            }
        }

        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = { swipe(false, scope, offset, current, top, ::decide, ::advance) }, modifier = Modifier.weight(1f).height(52.dp)) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Skip")
            }
            Button(
                onClick = { swipe(true, scope, offset, current, top, ::decide, ::advance) },
                enabled = top != null,
                modifier = Modifier.weight(1f).height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Positive),
            ) {
                Text(topLabel); Spacer(Modifier.width(6.dp)); Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, Modifier.size(18.dp))
            }
        }
        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Swipe, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Swipe right: ${topLabel.lowercase()} · left: skip · or tap any action",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun swipe(
    right: Boolean,
    scope: kotlinx.coroutines.CoroutineScope,
    offset: Animatable<Float, androidx.compose.animation.core.AnimationVector1D>,
    item: PeekItem,
    top: ActionId?,
    decide: (PeekItem, ActionId, String?) -> Unit,
    advance: (Decision) -> Unit,
) {
    scope.launch {
        offset.animateTo(if (right) 1600f else -1600f, tween(220))
        if (right && top != null) decide(item, top, null) else advance(Decision(item.id, DecisionKind.SKIPPED, null, null))
    }
}

@Composable
private fun SwipeStamp(text: String, color: Color, alpha: Float, modifier: Modifier) {
    if (alpha <= 0.02f) return
    Box(
        modifier.alpha(alpha).graphicsLayer { rotationZ = -8f }
            .background(color.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
            .padding(horizontal = 14.dp, vertical = 6.dp),
    ) { Text(text, color = color, fontWeight = FontWeight.Bold, fontSize = 20.sp, letterSpacing = 1.5.sp) }
}

@Composable
private fun TriageSummary(session: TriageSession, onDone: () -> Unit) {
    val acted = session.decisions.filter { it.kind == DecisionKind.ACTED }
    val opened = session.decisions.count { it.kind == DecisionKind.OPENED }
    val skipped = session.decisions.count { it.kind == DecisionKind.SKIPPED }
    val seconds = ((if (session.finishedAt > 0) session.finishedAt else SystemClock.elapsedRealtime()) - session.startedAt) / 1000
    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Box(Modifier.size(88.dp).background(Positive.copy(alpha = 0.14f), CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.DoneAll, null, tint = Positive, modifier = Modifier.size(44.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text("${acted.size} handled, $opened app${if (opened == 1) "" else "s"} opened", style = MaterialTheme.typography.headlineSmall)
        Text("in $seconds s · $skipped skipped and left in your notifications", style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(20.dp))
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                acted.groupBy { it.action?.let { a -> ActionCatalog.spec(a).label } ?: "App action" }.forEach { (label, list) ->
                    Row { Text(label, modifier = Modifier.weight(1f)); Text("${list.size}", fontWeight = FontWeight.SemiBold) }
                }
                if (acted.isEmpty()) Text("Nothing handled this time.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(24.dp))
        FilledTonalButton(onClick = onDone, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Back to notifications") }
    }
}
