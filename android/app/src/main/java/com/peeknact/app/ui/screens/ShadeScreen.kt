package com.peeknact.app.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.peeknact.app.data.ItemState
import com.peeknact.app.data.LongPressBehavior
import com.peeknact.app.data.PeekItem
import com.peeknact.app.data.PeekRepository
import com.peeknact.app.data.PeekSettings
import com.peeknact.app.data.Scenarios
import com.peeknact.app.data.TapBehavior
import com.peeknact.app.service.DemoNotifier
import com.peeknact.app.service.NotificationAccess
import com.peeknact.app.study.StudyCondition
import com.peeknact.app.study.StudyLog
import com.peeknact.app.ui.AppController
import com.peeknact.app.ui.Screen
import com.peeknact.app.ui.components.AppBadge
import com.peeknact.app.ui.components.NotificationCard
import com.peeknact.app.ui.components.PeekGestureCallbacks
import com.peeknact.app.ui.components.SectionLabel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShadeScreen(c: AppController) {
    val items by PeekRepository.items.collectAsState()
    val live by PeekRepository.live.collectAsState()
    val settings by PeekSettings.state.collectAsState()
    val session by StudyLog.session.collectAsState()
    val condition = session?.takeIf { it.running }?.condition
    val context = LocalContext.current
    var listenerOn by remember { mutableStateOf(NotificationAccess.isEnabled(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { listenerOn = NotificationAccess.isEnabled(context) }
    var showBrief by remember { mutableStateOf(false) }
    var handledOpen by remember { mutableStateOf(false) }

    val active = items.filter { it.state == ItemState.ACTIVE }
    val handled = items.filter { it.state == ItemState.HANDLED }
    val showOptions = condition != StudyCondition.TAP_TO_OPEN
    val canTriage = condition == null || condition == StudyCondition.TRIAGE

    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) DemoNotifier.post(context, active) else c.show("Allow notifications to send the demo to the system shade", null)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (condition == null) {
                TopAppBar(
                    title = {
                        Column {
                            Text("Peek n Act", style = MaterialTheme.typography.titleLarge)
                            Text("Look, then act. Without opening the app.", style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    },
                    actions = {
                        IconButton(onClick = { c.push(Screen.Study) }) { Icon(Icons.Rounded.Science, "Study mode") }
                        IconButton(onClick = { c.push(Screen.Customize) }) { Icon(Icons.Rounded.Tune, "Customize") }
                        IconButton(onClick = { c.push(Screen.About) }) { Icon(Icons.Rounded.HelpOutline, "How it works") }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                )
            } else {
                StudyBar(session!!.participant, session!!.position, session!!.order.size, condition,
                    onBrief = { showBrief = true },
                    onFinish = {
                        StudyLog.finishTrial()
                        c.home(); c.push(Screen.Study)
                    })
            }
        },
    ) { pad ->
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = pad.calculateTopPadding() + 4.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            if (condition == null && !settings.onboarded) item("hint") {
                GestureHint(settings.tap, settings.longPress) { PeekSettings.update { it.copy(onboarded = true) } }
            }

            item("header") {
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(if (active.isEmpty()) "Notifications" else "${active.size + if (condition == null) live.size else 0} notifications",
                            style = MaterialTheme.typography.titleMedium)
                        Text(
                            when (condition) {
                                null -> gestureSummary(settings.tap, settings.longPress)
                                StudyCondition.TAP_TO_OPEN -> "Tap a notification to open its app"
                                StudyCondition.PREVIEW -> "Tap opens the app · long-press or ⋯ to preview"
                                StudyCondition.PEEK_ACT -> "Tap opens the app · long-press or ⋯ to peek and act"
                                StudyCondition.TRIAGE -> "Use Peek all to go through everything at once"
                            },
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (canTriage && active.isNotEmpty()) {
                        Button(onClick = { c.push(Screen.Triage) }) {
                            Icon(Icons.Rounded.Style, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Peek all")
                        }
                    }
                }
            }

            items(active, key = { it.id }) { item -> Row(Modifier.animateItem()) { ShadeCard(c, item, showOptions) } }

            if (active.isEmpty()) item("empty") { AllCaughtUp() }

            if (condition == null && live.isNotEmpty()) {
                item("liveLabel") { SectionLabel("From your phone · live") }
                items(live, key = { it.id }) { item -> Row(Modifier.animateItem()) { ShadeCard(c, item, true) } }
            }

            if (condition == null && !listenerOn) item("mirror") {
                InfoCard(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "Peek at your real notifications",
                    text = "Give Peek n Act notification access to mirror notifications from Gmail, WhatsApp and other apps here, with their own actions plus yours.",
                    action = "Allow access",
                ) { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
            }

            if (handled.isNotEmpty()) item("handled") {
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer) {
                    Column(Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth().clickable { handledOpen = !handledOpen }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.DoneAll, null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.width(10.dp))
                            Text("Handled without opening an app: ${handled.size}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            Icon(if (handledOpen) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null)
                        }
                        AnimatedVisibility(handledOpen) {
                            Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                handled.forEach { h ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        AppBadge(h.category, size = 22.dp)
                                        Spacer(Modifier.width(10.dp))
                                        Text(h.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, modifier = Modifier.weight(1f))
                                        Text(h.outcome ?: "", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (condition == null) item("controls") {
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { PeekRepository.resetDemo(); c.show("Demo inbox reset", null) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Refresh, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Reset demo")
                    }
                    FilledTonalButton(onClick = {
                        if (Build.VERSION.SDK_INT >= 33 && !DemoNotifier.canPost(context)) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        else { DemoNotifier.post(context, active); c.show("Sent ${active.size} to the system shade. Use the Peek button there.", null) }
                    }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.NotificationsActive, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Send to shade")
                    }
                }
            }
        }
    }

    if (showBrief) BriefDialog { showBrief = false }
}

@Composable
private fun ShadeCard(c: AppController, item: PeekItem, showOptions: Boolean) {
    NotificationCard(
        item = item,
        highlighted = c.peekId == item.id || c.radial?.item?.id == item.id,
        showOptions = showOptions,
        callbacks = PeekGestureCallbacks(
            onTap = { c.onTap(item) },
            onLongPress = { at -> c.onLongPress(item, at) },
            wantsDrag = { c.wantsRadial() },
            onDrag = { c.dragRadial(it) },
            onRelease = { c.releaseRadial() },
        ),
        onOptions = { c.onOptions(item) },
    )
}

fun gestureSummary(tap: TapBehavior, long: LongPressBehavior): String {
    val t = if (tap == TapBehavior.OPEN_APP) "Tap opens the app" else "Tap peeks"
    val l = when (long) {
        LongPressBehavior.PEEK -> "long-press or ⋯ to peek and act"
        LongPressBehavior.TOP_ACTION -> "long-press runs your top action"
        LongPressBehavior.RADIAL -> "hold and drag for the radial menu"
    }
    return "$t · $l"
}

@Composable
private fun GestureHint(tap: TapBehavior, long: LongPressBehavior, onDismiss: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.large) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
            Icon(Icons.Rounded.TouchApp, null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Try it", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                Text(
                    "${gestureSummary(tap, long)}. Every action has Undo. Peek all turns the whole list into a deck you can swipe through.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) { Icon(Icons.Rounded.Close, "Dismiss") }
        }
    }
}

@Composable
fun InfoCard(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, text: String, action: String, onAction: () -> Unit) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface, shadowElevation = 1.dp) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(36.dp).background(MaterialTheme.colorScheme.secondaryContainer, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(icon, null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
                Text(title, style = MaterialTheme.typography.titleSmall)
            }
            Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
            TextButton(onClick = onAction, modifier = Modifier.align(Alignment.End)) { Text(action) }
        }
    }
}

@Composable
private fun AllCaughtUp() {
    Column(Modifier.fillMaxWidth().padding(vertical = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(72.dp).background(MaterialTheme.colorScheme.secondaryContainer, CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.DoneAll, null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(36.dp))
        }
        Spacer(Modifier.height(12.dp))
        Text("All caught up", style = MaterialTheme.typography.titleMedium)
        Text("Nothing waiting. Reset the demo to try again.", style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

@Composable
private fun StudyBar(participant: Int, position: Int, total: Int, condition: StudyCondition, onBrief: () -> Unit, onFinish: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.primaryContainer) {
        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(top = 8.dp, start = 16.dp, end = 16.dp, bottom = 12.dp)) {
            Text("Participant $participant · Task ${position + 1} of $total", style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer)
            Text("${condition.code} · ${condition.title}", style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.SemiBold)
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onBrief) { Text("Task brief") }
                Button(onClick = onFinish) { Text("I'm done") }
            }
        }
    }
}

@Composable
fun BriefDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Got it") } },
        title = { Text("Your task") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Handle every notification. Rules:", style = MaterialTheme.typography.bodyMedium)
                Scenarios.briefRules.forEachIndexed { i, r -> Text("${i + 1}. $r", style = MaterialTheme.typography.bodyMedium) }
            }
        },
    )
}
