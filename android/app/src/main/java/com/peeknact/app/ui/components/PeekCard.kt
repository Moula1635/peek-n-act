package com.peeknact.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.peeknact.app.data.ActionCatalog
import com.peeknact.app.data.ActionId
import com.peeknact.app.data.AppCategory
import com.peeknact.app.data.DetectedEntity
import com.peeknact.app.data.EntityDetector
import com.peeknact.app.data.EntityType
import com.peeknact.app.data.InputKind
import com.peeknact.app.data.PeekItem
import com.peeknact.app.data.SystemAction

enum class PeekMode { FULL, PREVIEW_ONLY }

/** A cross-app action offered by a detected-content chip. */
data class ChipOption(val label: String, val entity: DetectedEntity, val kind: Kind) {
    enum class Kind { ADD_CALENDAR, ADD_CALENDAR_AND_REPLY, OPEN_MAPS, COPY, OPEN_LINK, CALL }
}

fun chipOptions(e: DetectedEntity, category: AppCategory): List<ChipOption> = when (e.type) {
    EntityType.DATE_TIME -> buildList {
        add(ChipOption("Add to calendar", e, ChipOption.Kind.ADD_CALENDAR))
        if (category == AppCategory.MAIL || category == AppCategory.MESSAGES)
            add(ChipOption("Add + reply \"Works for me\"", e, ChipOption.Kind.ADD_CALENDAR_AND_REPLY))
    }
    EntityType.ADDRESS -> listOf(ChipOption("Open in Maps", e, ChipOption.Kind.OPEN_MAPS), ChipOption("Copy address", e, ChipOption.Kind.COPY))
    EntityType.CODE -> listOf(ChipOption("Copy code", e, ChipOption.Kind.COPY))
    EntityType.LINK -> listOf(ChipOption("Open link", e, ChipOption.Kind.OPEN_LINK), ChipOption("Copy link", e, ChipOption.Kind.COPY))
    EntityType.TRACKING -> listOf(ChipOption("Copy tracking number", e, ChipOption.Kind.COPY))
    EntityType.PHONE -> listOf(ChipOption("Call", e, ChipOption.Kind.CALL), ChipOption("Copy number", e, ChipOption.Kind.COPY))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PeekCardContent(
    item: PeekItem,
    mode: PeekMode,
    actions: List<ActionId>,
    showChips: Boolean,
    undoSeconds: Int,
    onAction: (ActionId, String?) -> Unit,
    onSystemAction: (SystemAction, String?) -> Unit,
    onChip: (ChipOption) -> Unit,
    onOpenApp: () -> Unit,
    modifier: Modifier = Modifier,
    initialPending: ActionId? = null,
) {
    var pending by remember(item.id) { mutableStateOf(initialPending) }
    var pendingSystem by remember(item.id) { mutableStateOf<SystemAction?>(null) }
    var openChip by remember(item.id) { mutableStateOf<DetectedEntity?>(null) }
    val entities = remember(item.id) {
        if (showChips && item.category != AppCategory.CLOCK) EntityDetector.detect(item.fullText) else emptyList()
    }

    Column(modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 20.dp)) {
        // 1. Header: app, sender, time, Open app (always available: user control and freedom)
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppBadge(item.category, size = 40.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("${item.appLabel} · ${minutesLabel(item.minutesAgo)}", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(item.sender, style = MaterialTheme.typography.titleMedium, maxLines = 1)
            }
            TextButton(onClick = onOpenApp) {
                Text("Open app")
                Spacer(Modifier.width(4.dp))
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.size(16.dp))
            }
        }
        Spacer(Modifier.height(12.dp))

        // 2. The content itself: enough to decide without opening the app
        Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = MaterialTheme.shapes.medium) {
            Column(Modifier.fillMaxWidth().heightIn(max = if (mode == PeekMode.PREVIEW_ONLY) 420.dp else 300.dp)
                .verticalScroll(rememberScrollState()).padding(16.dp)) {
                PeekBody(item)
            }
        }

        // 3. Detected content chips with chained cross-app actions
        if (entities.isNotEmpty() && mode == PeekMode.FULL) {
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text("Found in this message", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                entities.forEach { e ->
                    AssistChip(
                        onClick = { openChip = if (openChip == e) null else e },
                        label = { Text(e.text, maxLines = 1) },
                        leadingIcon = { Icon(e.type.icon(), null, Modifier.size(AssistChipDefaults.IconSize)) },
                        colors = if (openChip == e) AssistChipDefaults.assistChipColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                        else AssistChipDefaults.assistChipColors(),
                    )
                }
            }
            AnimatedVisibility(openChip != null, enter = expandVertically(), exit = shrinkVertically()) {
                val e = openChip
                if (e != null) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    chipOptions(e, item.category).forEach { opt ->
                        Button(onClick = { onChip(opt); openChip = null }) { Text(opt.label) }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        if (mode == PeekMode.PREVIEW_ONLY) {
            Button(onClick = onOpenApp, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text("Open ${item.appLabel} to act")
            }
            Text("Preview mode: this condition only lets you look.", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp).fillMaxWidth(),
                textAlign = TextAlign.Center)
            return@Column
        }

        // 4. The real app's own actions (live notifications only)
        if (item.isLive && item.systemActions.isNotEmpty()) {
            Text("From ${item.appLabel}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item.systemActions.forEach { sa ->
                    OutlinedButton(onClick = { if (sa.acceptsReply) pendingSystem = sa else onSystemAction(sa, null) }) { Text(sa.label) }
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        // 5. The user's own action set, in the user's order
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            maxItemsInEachRow = if (actions.size <= 4) 4 else 3,
        ) {
            actions.forEach { id ->
                val spec = ActionCatalog.spec(id)
                ActionTile(
                    id = id, label = if ((id == ActionId.STAR || id == ActionId.STAR_MESSAGE) && item.starred) "Unstar" else spec.label,
                    destructive = spec.destructive, selected = pending == id,
                    modifier = Modifier.weight(1f),
                ) {
                    if (spec.input == InputKind.None) onAction(id, null) else pending = if (pending == id) null else id
                }
            }
        }

        val p = pending
        AnimatedVisibility(p != null || pendingSystem != null, enter = expandVertically(), exit = shrinkVertically()) {
            Column(Modifier.padding(top = 12.dp)) {
                val sys = pendingSystem
                if (sys != null) {
                    ReplyInput("Reply via ${item.appLabel}…", listOf("👍", "On my way", "Thanks!")) { onSystemAction(sys, it) }
                } else if (p != null) {
                    when (val input = ActionCatalog.spec(p).input) {
                        is InputKind.Text -> ReplyInput(input.hint, input.suggestions) { onAction(p, it) }
                        is InputKind.Choice -> FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            input.options.forEach { o -> SuggestionChip(onClick = { onAction(p, o) }, label = { Text(o) }) }
                        }
                        InputKind.Emoji -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            listOf("👍", "❤️", "😂", "🎉", "😮", "🙏").forEach { e ->
                                Box(
                                    Modifier.size(48.dp).background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape)
                                        .clickable { onAction(p, e) },
                                    contentAlignment = Alignment.Center,
                                ) { Text(e, fontSize = 22.sp) }
                            }
                        }
                        InputKind.None -> Unit
                    }
                }
            }
        }

        val destructive = actions.map { ActionCatalog.spec(it) }.filter { it.destructive && it.effect != null }
        if (destructive.isNotEmpty()) {
            Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Info, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    destructive.joinToString(" · ") { "${it.label}: ${it.effect!!.lowercase()}" } + " · Undo for $undoSeconds s",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun ActionTile(id: ActionId, label: String, destructive: Boolean, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val tint = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    Column(
        modifier.widthIn(min = 72.dp).clip16().clickable(onClick = onClick).padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(52.dp).background(
                if (selected) tint else tint.copy(alpha = 0.12f), RoundedCornerShape(18.dp),
            ),
            contentAlignment = Alignment.Center,
        ) { Icon(id.icon(), null, tint = if (selected) Color.White else tint) }
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1,
            color = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
    }
}

private fun Modifier.clip16() = this.then(Modifier.clipRounded())

@Composable
private fun ReplyInput(hint: String, suggestions: List<String>, onSend: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            suggestions.take(3).forEach { s -> SuggestionChip(onClick = { onSend(s) }, label = { Text(s, maxLines = 1) }) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = text, onValueChange = { text = it }, placeholder = { Text(hint) },
                modifier = Modifier.weight(1f), shape = RoundedCornerShape(24.dp), maxLines = 3,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { if (text.isNotBlank()) onSend(text.trim()) }),
            )
            Spacer(Modifier.width(8.dp))
            FilledIconButton(onClick = { if (text.isNotBlank()) onSend(text.trim()) }, enabled = text.isNotBlank()) {
                Icon(Icons.AutoMirrored.Rounded.Send, "Send")
            }
        }
    }
}

/** The item's content, laid out for its category. Shared by the Peek card, the Triage Deck and the in-app view. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PeekBody(item: PeekItem, large: Boolean = false) {
    when (item.category) {
        AppCategory.MESSAGES -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            item.thread.takeLast(5).forEach { line -> ChatBubble(line.text, line.mine) }
            if (item.thread.isEmpty()) ChatBubble(item.body, false)
            if (item.reaction != null) Text("You reacted ${item.reaction}", style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        AppCategory.CLOCK -> Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(item.body.substringAfter("· ").ifBlank { item.body }, fontSize = if (large) 56.sp else 40.sp, fontWeight = FontWeight.Light)
            Text(item.title, style = MaterialTheme.typography.titleMedium)
            Text(item.body.substringBefore(" ·"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            Facts(item.facts)
        }
        else -> Column {
            Text(item.title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Text(item.body, style = MaterialTheme.typography.bodyMedium)
            if (item.facts.isNotEmpty()) { Spacer(Modifier.height(10.dp)); Facts(item.facts) }
            if (item.attachments.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item.attachments.forEach { a ->
                        AssistChip(onClick = {}, label = { Text(a) }, leadingIcon = { Icon(Icons.Rounded.AttachFile, null, Modifier.size(16.dp)) })
                    }
                }
            }
        }
    }
    item.outcome?.let {
        Spacer(Modifier.height(10.dp))
        HorizontalDivider()
        Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun Facts(facts: List<Pair<String, String>>) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        facts.forEach { (k, v) ->
            Row {
                Text(k, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(84.dp))
                Text(v, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
fun ChatBubble(text: String, mine: Boolean) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
        Surface(
            color = if (mine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp, 18.dp, if (mine) 4.dp else 18.dp, if (mine) 18.dp else 4.dp),
            modifier = Modifier.widthIn(max = 280.dp),
        ) {
            Text(text, color = if (mine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
        }
    }
}
