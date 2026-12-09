package com.peeknact.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.peeknact.app.data.ActionCatalog
import com.peeknact.app.data.ActionId
import com.peeknact.app.data.ActionSource
import com.peeknact.app.data.AppCategory
import com.peeknact.app.data.InputKind
import com.peeknact.app.data.PeekItem
import com.peeknact.app.data.PeekRepository
import com.peeknact.app.ui.AppController
import com.peeknact.app.ui.components.Avatar
import com.peeknact.app.ui.components.ChatBubble
import com.peeknact.app.ui.components.PeekBody
import com.peeknact.app.ui.components.color
import com.peeknact.app.ui.components.icon
import com.peeknact.app.ui.components.minutesLabel

/**
 * Stands in for "opening the app": a full-screen, app-styled view of the item with the app's own
 * controls. Every visit here is logged as an app switch in the study.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InAppScreen(c: AppController, itemId: String) {
    val items by PeekRepository.items.collectAsState()
    val item = items.firstOrNull { it.id == itemId }
    if (item == null) { androidx.compose.runtime.LaunchedEffect(Unit) { c.back() }; return }
    val appActions = ActionCatalog.defaults.getValue(item.category)
    var choiceFor by remember { mutableStateOf<ActionId?>(null) }
    val brand = item.category.color()

    fun run(id: ActionId, input: String? = null) {
        val spec = ActionCatalog.spec(id)
        if (spec.input != InputKind.None && input == null && id != ActionId.REPLY) { choiceFor = id; return }
        c.act(item, id, input, ActionSource.IN_APP)
        if (spec.resolves) c.back()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(item.category.appName, fontWeight = FontWeight.SemiBold) },
                navigationIcon = { IconButton(onClick = { c.back() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") } },
                actions = {
                    appActions.filter { it != ActionId.REPLY }.take(4).forEach { id ->
                        IconButton(onClick = { run(id) }) {
                            Icon(id.icon(), ActionCatalog.spec(id).label,
                                tint = if (id in setOf(ActionId.STAR, ActionId.STAR_MESSAGE) && item.starred) Color(0xFFF5B400) else Color.White)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = brand, titleContentColor = Color.White,
                    navigationIconContentColor = Color.White, actionIconContentColor = Color.White),
            )
        },
        bottomBar = {
            if (ActionId.REPLY in appActions) Composer(item) { run(ActionId.REPLY, it) }
        },
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
            when (item.category) {
                AppCategory.MAIL -> {
                    Text(item.title, style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(16.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Avatar(item.sender, brand)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(item.sender, style = MaterialTheme.typography.titleSmall)
                            Text("to me · ${minutesLabel(item.minutesAgo)} ago", style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(item.body, style = MaterialTheme.typography.bodyLarge)
                    item.outcome?.let { Text(it, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(top = 16.dp)) }
                }
                AppCategory.MESSAGES -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Avatar(item.sender, brand)
                        Spacer(Modifier.width(12.dp))
                        Text(item.sender, style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(16.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        item.thread.forEach { ChatBubble(it.text, it.mine) }
                    }
                }
                else -> {
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface) {
                        Column(Modifier.fillMaxWidth().padding(20.dp)) { PeekBody(item, large = true) }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
            HorizontalDivider()
            Text("${item.category.appName} actions", style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 12.dp))
            appActions.filter { it != ActionId.REPLY }.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                    row.forEach { id ->
                        val spec = ActionCatalog.spec(id)
                        OutlinedButton(onClick = { run(id) }, modifier = Modifier.weight(1f)) {
                            Icon(id.icon(), null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(spec.label)
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }

    choiceFor?.let { id ->
        val spec = ActionCatalog.spec(id)
        val options = when (val input = spec.input) {
            is InputKind.Choice -> input.options
            is InputKind.Text -> input.suggestions
            InputKind.Emoji -> listOf("👍", "❤️", "😂", "🎉", "😮", "🙏")
            InputKind.None -> emptyList()
        }
        AlertDialog(
            onDismissRequest = { choiceFor = null },
            confirmButton = { TextButton(onClick = { choiceFor = null }) { Text("Cancel") } },
            title = { Text(spec.label) },
            text = {
                Column {
                    options.forEach { o ->
                        Text(o, fontSize = if (spec.input == InputKind.Emoji) 24.sp else 16.sp,
                            modifier = Modifier.fillMaxWidth().clickable { choiceFor = null; run(id, o) }.padding(vertical = 12.dp))
                    }
                }
            },
        )
    }
}

@Composable
private fun Composer(item: PeekItem, onSend: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 6.dp) {
        Row(Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = text, onValueChange = { text = it },
                placeholder = { Text(if (item.category == AppCategory.MAIL) "Reply to ${item.sender.substringBefore(' ')}…" else "Message") },
                modifier = Modifier.weight(1f), shape = RoundedCornerShape(24.dp), maxLines = 4,
            )
            Spacer(Modifier.width(8.dp))
            FilledIconButton(onClick = { if (text.isNotBlank()) { onSend(text.trim()); text = "" } }, enabled = text.isNotBlank()) {
                Icon(Icons.AutoMirrored.Rounded.Send, "Send")
            }
        }
    }
}
