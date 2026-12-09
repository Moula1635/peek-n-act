package com.peeknact.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.peeknact.app.data.ActionCatalog
import com.peeknact.app.data.ActionId
import com.peeknact.app.data.PeekItem
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** Live state of a press-hold-drag radial menu over one notification. */
class RadialState(val item: PeekItem, val actions: List<ActionId>, start: Offset) {
    var pointer by mutableStateOf(start)
    var center by mutableStateOf(start)
    var radiusPx by mutableStateOf(1f)
    var deadZonePx by mutableStateOf(1f)

    private fun angleOf(i: Int): Double = -Math.PI / 2 + i * 2 * Math.PI / actions.size

    val selected: Int?
        get() {
            val d = pointer - center
            if (sqrt(d.x * d.x + d.y * d.y) < deadZonePx) return null
            val a = atan2(d.y.toDouble(), d.x.toDouble())
            return actions.indices.minByOrNull { i: Int ->
                var diff = (a - angleOf(i)) % (2 * Math.PI)
                if (diff > Math.PI) diff -= 2 * Math.PI
                if (diff < -Math.PI) diff += 2 * Math.PI
                kotlin.math.abs(diff)
            }
        }

    fun position(i: Int): Offset = Offset(
        (center.x + radiusPx * cos(angleOf(i))).toFloat(),
        (center.y + radiusPx * sin(angleOf(i))).toFloat(),
    )
}

@Composable
fun RadialMenuOverlay(state: RadialState) {
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f))) {
        val radius = with(density) { 104.dp.toPx() }
        val margin = with(density) { 64.dp.toPx() }
        val w = with(density) { maxWidth.toPx() }
        val h = with(density) { maxHeight.toPx() }
        state.radiusPx = radius
        state.deadZonePx = with(density) { 44.dp.toPx() }
        state.center = Offset(
            state.center.x.coerceIn(radius + margin, (w - radius - margin).coerceAtLeast(radius + margin)),
            state.center.y.coerceIn(radius + margin, (h - radius - margin).coerceAtLeast(radius + margin)),
        )
        val sel = state.selected
        val hubPx = with(density) { 64.dp.toPx() }
        Box(
            Modifier
                .offset { IntOffset((state.center.x - hubPx / 2).roundToInt(), (state.center.y - hubPx / 2).roundToInt()) }
                .size(64.dp)
                .background(MaterialTheme.colorScheme.surface, CircleShape)
                .border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), CircleShape),
            contentAlignment = Alignment.Center,
        ) { AppBadge(state.item.category, size = 34.dp) }

        val bubblePx = with(density) { 60.dp.toPx() }
        val labelPx = with(density) { 96.dp.toPx() }
        state.actions.forEachIndexed { i, id ->
            val p = state.position(i)
            val active = sel == i
            val scale by animateFloatAsState(if (active) 1.18f else 1f, label = "bubble")
            val spec = ActionCatalog.spec(id)
            Column(
                Modifier.offset { IntOffset((p.x - labelPx / 2).roundToInt(), (p.y - bubblePx / 2).roundToInt()) }.width(96.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier.size(60.dp).scale(scale)
                        .background(
                            when {
                                active && spec.destructive -> MaterialTheme.colorScheme.error
                                active -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.surface
                            },
                            CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        id.icon(), spec.label,
                        tint = if (active) Color.White else if (spec.destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                    )
                }
                Text(
                    spec.label, color = Color.White, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp).background(Color.Black.copy(alpha = 0.35f), RoundedCornerShape(6.dp)).padding(horizontal = 4.dp),
                    maxLines = 1,
                )
            }
        }
        Text(
            if (sel == null) "Drag to an action · release here for the Peek card" else "Release to ${ActionCatalog.spec(state.actions[sel]).label.lowercase()}",
            color = Color.White, style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 48.dp),
        )
    }
}
