package com.peeknact.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.peeknact.app.data.ActionCatalog
import com.peeknact.app.data.AppCategory
import com.peeknact.app.data.LongPressBehavior
import com.peeknact.app.data.PeekSettings
import com.peeknact.app.data.TapBehavior
import com.peeknact.app.ui.AppController
import com.peeknact.app.ui.components.AppBadge
import com.peeknact.app.ui.components.SectionLabel
import com.peeknact.app.ui.components.icon

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomizeScreen(c: AppController) {
    val s by PeekSettings.state.collectAsState()
    var expanded by remember { mutableStateOf<AppCategory?>(AppCategory.MAIL) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Customize") },
                navigationIcon = { IconButton(onClick = { c.back() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { pad ->
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = pad.calculateTopPadding(), bottom = 48.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item { SectionLabel("Gestures") }
            item {
                Panel {
                    Text("Tap a notification", style = MaterialTheme.typography.titleSmall)
                    Text("Keeping tap as Open app matches every other Android phone.", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.size(8.dp))
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        TapBehavior.entries.forEachIndexed { i, t ->
                            SegmentedButton(
                                selected = s.tap == t, onClick = { PeekSettings.update { it.copy(tap = t) } },
                                shape = SegmentedButtonDefaults.itemShape(i, TapBehavior.entries.size),
                            ) { Text(t.label) }
                        }
                    }
                    Spacer(Modifier.size(16.dp))
                    Text("Long-press a notification", style = MaterialTheme.typography.titleSmall)
                    LongPressBehavior.entries.forEach { l ->
                        Row(
                            Modifier.fillMaxWidth().selectable(s.longPress == l, role = Role.RadioButton) { PeekSettings.update { it.copy(longPress = l) } }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = s.longPress == l, onClick = null)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(l.label, style = MaterialTheme.typography.bodyLarge)
                                Text(l.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    Text("The ⋯ button always opens the Peek card, so the feature stays discoverable.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp))
                }
            }
            item {
                Panel {
                    Text("Undo window: ${s.undoSeconds} seconds", style = MaterialTheme.typography.titleSmall)
                    Slider(value = s.undoSeconds.toFloat(), onValueChange = { v -> PeekSettings.update { it.copy(undoSeconds = v.toInt()) } },
                        valueRange = 3f..10f, steps = 6)
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    ToggleRow("Detected-content chips", "Dates, addresses, codes and links become one-tap actions", s.showChips) { v ->
                        PeekSettings.update { it.copy(showChips = v) }
                    }
                    ToggleRow("Haptic feedback", "A light buzz on long-press and on each action", s.haptics) { v ->
                        PeekSettings.update { it.copy(haptics = v) }
                    }
                }
            }

            item {
                SectionLabel("Actions per app") {
                    androidx.compose.material3.TextButton(onClick = { PeekSettings.resetActions(); c.show("Actions reset to defaults", null) }) {
                        Text("Reset")
                    }
                }
            }
            item {
                Text("You choose which actions appear and in what order, not the app developer. The first one is your top action: it runs on swipe-right in the Triage Deck.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            items(AppCategory.entries.filter { it != AppCategory.OTHER }) { cat ->
                val enabled = s.actionsFor(cat)
                val disabled = ActionCatalog.available(cat).filterNot { it in enabled }
                val open = expanded == cat
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface) {
                    Column {
                        Row(Modifier.fillMaxWidth().clickable { expanded = if (open) null else cat }.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            AppBadge(cat, size = 32.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(cat.label, style = MaterialTheme.typography.titleSmall)
                                Text(enabled.joinToString(" · ") { ActionCatalog.spec(it).label }, style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                            Icon(if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null)
                        }
                        AnimatedVisibility(open) {
                            Column(Modifier.padding(start = 8.dp, end = 8.dp, bottom = 12.dp)) {
                                enabled.forEachIndexed { i, id ->
                                    val spec = ActionCatalog.spec(id)
                                    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text("${i + 1}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.width(24.dp).padding(start = 8.dp))
                                        Icon(id.icon(), null, tint = if (spec.destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp))
                                        Spacer(Modifier.width(12.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(spec.label, style = MaterialTheme.typography.bodyLarge)
                                            if (i == 0) Text("Top action", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                        }
                                        IconButton(onClick = { PeekSettings.setActions(cat, enabled.move(i, i - 1)) }, enabled = i > 0) {
                                            Icon(Icons.Rounded.KeyboardArrowUp, "Move up")
                                        }
                                        IconButton(onClick = { PeekSettings.setActions(cat, enabled.move(i, i + 1)) }, enabled = i < enabled.lastIndex) {
                                            Icon(Icons.Rounded.KeyboardArrowDown, "Move down")
                                        }
                                        Switch(checked = true, enabled = enabled.size > 1, onCheckedChange = { PeekSettings.setActions(cat, enabled - id) })
                                    }
                                }
                                if (disabled.isNotEmpty()) {
                                    Text("Hidden", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(start = 8.dp, top = 8.dp, bottom = 4.dp))
                                    disabled.forEach { id ->
                                        Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Spacer(Modifier.width(24.dp))
                                            Icon(id.icon(), null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                                            Spacer(Modifier.width(12.dp))
                                            Text(ActionCatalog.spec(id).label, style = MaterialTheme.typography.bodyLarge,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                                            Switch(checked = false, enabled = enabled.size < 6, onCheckedChange = { PeekSettings.setActions(cat, enabled + id) })
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item {
                OutlinedButton(onClick = { PeekSettings.update { it.copy(onboarded = false) }; c.back() }, modifier = Modifier.fillMaxWidth()) {
                    Text("Show the gesture tip again")
                }
            }
        }
    }
}

private fun <T> List<T>.move(from: Int, to: Int): List<T> {
    if (to !in indices) return this
    val m = toMutableList(); val x = m.removeAt(from); m.add(to, x); return m
}

@Composable
private fun Panel(content: @Composable () -> Unit) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) { content() }
    }
}

@Composable
private fun ToggleRow(title: String, detail: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
