package com.peeknact.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.peeknact.app.data.PeekItem

@Composable
fun NotificationCard(
    item: PeekItem,
    highlighted: Boolean,
    showOptions: Boolean,
    callbacks: PeekGestureCallbacks,
    onOptions: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg by animateColorAsState(
        if (highlighted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        label = "cardBg",
    )
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = "${item.appLabel} notification from ${item.sender}: ${item.title}" }
            .peekGestures(item.id, callbacks),
        shape = MaterialTheme.shapes.large,
        color = bg,
        tonalElevation = 0.dp,
        shadowElevation = 1.dp,
    ) {
        Row(Modifier.padding(start = 14.dp, top = 14.dp, bottom = 14.dp, end = 6.dp), verticalAlignment = Alignment.Top) {
            AppBadge(item.category, size = 34.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${item.appLabel} · ${minutesLabel(item.minutesAgo)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (item.starred) {
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.Rounded.Star, "Starred", tint = Color(0xFFF5B400), modifier = Modifier.size(14.dp))
                    }
                    if (item.muted) {
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.Rounded.NotificationsOff, "Muted", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                    }
                    if (item.reaction != null) {
                        Spacer(Modifier.width(6.dp)); Text(item.reaction, style = MaterialTheme.typography.labelMedium)
                    }
                    if (item.unread) {
                        Spacer(Modifier.width(6.dp))
                        Box(Modifier.size(7.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
                    }
                }
                Spacer(Modifier.padding(top = 2.dp))
                val headline = if (item.category == com.peeknact.app.data.AppCategory.MESSAGES) item.sender else item.title
                Text(headline, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val sub = when (item.category) {
                    com.peeknact.app.data.AppCategory.MAIL -> "${item.sender} — ${item.body.lineSequence().first()}"
                    com.peeknact.app.data.AppCategory.MESSAGES -> item.body
                    else -> item.body
                }
                Text(
                    sub, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
            if (showOptions) {
                FilledTonalIconButton(
                    onClick = onOptions,
                    modifier = Modifier.padding(start = 4.dp).size(36.dp),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                ) { Icon(Icons.Rounded.MoreHoriz, "Peek and act") }
            } else Spacer(Modifier.width(8.dp))
        }
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, trailing: @Composable (() -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween) {
        Text(text.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold)
        trailing?.invoke()
    }
}
