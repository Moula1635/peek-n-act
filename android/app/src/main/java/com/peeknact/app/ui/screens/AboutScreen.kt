package com.peeknact.app.ui.screens

import android.Manifest
import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.drawable.Icon as AndroidIcon
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.peeknact.app.R
import com.peeknact.app.service.DemoNotifier
import com.peeknact.app.service.NotificationAccess
import com.peeknact.app.service.PeekTileService
import com.peeknact.app.ui.AppController
import com.peeknact.app.ui.components.SectionLabel
import com.peeknact.app.ui.theme.Positive

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(c: AppController) {
    val context = LocalContext.current
    var listener by remember { mutableStateOf(NotificationAccess.isEnabled(context)) }
    var canPost by remember { mutableStateOf(DemoNotifier.canPost(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        listener = NotificationAccess.isEnabled(context); canPost = DemoNotifier.canPost(context)
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { canPost = it }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("How it works") },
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
            item {
                Card("Existing quick actions are buttons the app gives you. Peek n Act is a small workspace you control.",
                    "• Peek before you act: the full email, the last 5 chat messages, the alarm's details.\n" +
                        "• You choose the actions and their order per app, not the developer.\n" +
                        "• Triage Deck: every notification in one swipeable pass.\n" +
                        "• Actions that read the content: dates, addresses, codes and links become one-tap, cross-app steps.\n" +
                        "• Open app is always on the card, and every action can be undone.")
            }
            item { SectionLabel("Gestures") }
            item {
                Card("Tap keeps its normal meaning",
                    "Tap opens the app, like on any phone. Long-press or the ⋯ button opens the Peek card. You can remap tap and long-press in Customize, or switch long-press to a radial menu: hold, drag toward an action, release.")
            }
            item { SectionLabel("Set up on this phone") }
            item {
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface) {
                    Column(Modifier.fillMaxWidth().padding(8.dp)) {
                        Step("Notification access", "Mirror real notifications from your apps and run their own actions.", listener, "Open settings") {
                            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                        }
                        Step("Post notifications", "Send the demo inbox to the system shade, each with a Peek button.", canPost, "Allow") {
                            if (Build.VERSION.SDK_INT >= 33) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        Step("Quick Settings tile", "Open the Peek shade from the notification shade's tiles.", false, "Add tile") {
                            if (Build.VERSION.SDK_INT >= 33) {
                                context.getSystemService(StatusBarManager::class.java)?.requestAddTileService(
                                    ComponentName(context, PeekTileService::class.java), "Peek n Act",
                                    AndroidIcon.createWithResource(context, R.drawable.ic_tile), context.mainExecutor,
                                ) { }
                            } else c.show("Pull down Quick Settings, tap the pencil and drag Peek n Act in", null)
                        }
                    }
                }
            }
            item { SectionLabel("Honest limits") }
            item {
                Card("What a third-party app can and can't do",
                    "Android doesn't let an app change long-press in the system shade, so the Peek shade inside this app (and the Peek button on each notification) is where the gestures live. For real apps, Peek n Act can only run the actions those apps expose (like Reply or Mark as read) plus Clear and Snooze. Extra actions such as Star in Gmail would need each app's public API. The built-in demo apps support every action so the study is identical for every participant.")
            }
            item {
                Text("Peek n Act · HCI course prototype · v1.0", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
            }
        }
    }
}

@Composable
private fun Card(title: String, body: String) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp))
        }
    }
}

@Composable
private fun Step(title: String, detail: String, done: Boolean, action: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked, null,
            tint = if (done) Positive else MaterialTheme.colorScheme.outline)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (!done) TextButton(onClick = onClick) { Text(action) }
    }
}
