package com.peeknact.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.peeknact.app.data.PeekRepository
import com.peeknact.app.service.DemoNotifier
import com.peeknact.app.ui.AppController
import com.peeknact.app.ui.PeekApp
import com.peeknact.app.ui.theme.PeekTheme

class MainActivity : ComponentActivity() {
    private var pendingOpen by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        pendingOpen = intent?.getStringExtra(EXTRA_OPEN_ITEM)
        setContent {
            PeekTheme {
                val scope = rememberCoroutineScope()
                val controller = remember { AppController(applicationContext, scope, SnackbarHostState()) }
                LaunchedEffect(pendingOpen) {
                    val id = pendingOpen ?: return@LaunchedEffect
                    pendingOpen = null
                    DemoNotifier.cancel(applicationContext, id)
                    PeekRepository.get(id)?.let { controller.home(); controller.openApp(it) }
                }
                PeekApp(controller)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.getStringExtra(EXTRA_OPEN_ITEM)?.let { pendingOpen = it }
    }

    companion object {
        const val EXTRA_OPEN_ITEM = "open_item"
    }
}
