package com.peeknact.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.peeknact.app.data.ItemState
import com.peeknact.app.data.PeekRepository
import com.peeknact.app.service.DemoNotifier
import com.peeknact.app.ui.AppController
import com.peeknact.app.ui.PeekSheetHost
import com.peeknact.app.ui.theme.PeekTheme

/**
 * The floating Peek card, launched from the "Peek" button on a real notification.
 * It draws over whatever app is on screen, so the user never leaves their context.
 */
class PeekActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val id = intent?.getStringExtra(EXTRA_ITEM)
        val item = id?.let { PeekRepository.get(it) }
        if (item == null) { finish(); return }

        setContent {
            PeekTheme {
                val scope = rememberCoroutineScope()
                val controller = remember {
                    AppController(this, scope, SnackbarHostState(), onExternalClose = { if (!isFinishing) finish() })
                }
                controller.haptics = LocalHapticFeedback.current
                LaunchedEffect(Unit) { controller.openPeek(item) }
                val items by PeekRepository.items.collectAsState()
                LaunchedEffect(items) {
                    if (items.firstOrNull { it.id == item.id }?.state == ItemState.HANDLED) DemoNotifier.cancel(this@PeekActivity, item.id)
                }
                Box(Modifier.fillMaxSize().pointerInput(Unit) {
                    // After an action the card is gone: a tap anywhere returns to what the user was doing.
                    detectTapGestures { if (controller.peekId == null) finish() }
                }) {
                    PeekSheetHost(controller)
                    SnackbarHost(controller.snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(12.dp)) {
                        Snackbar(it, shape = MaterialTheme.shapes.medium)
                    }
                }
            }
        }
    }

    override fun finish() {
        super.finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, android.R.anim.fade_out)
    }

    companion object {
        const val EXTRA_ITEM = "item"
    }
}
