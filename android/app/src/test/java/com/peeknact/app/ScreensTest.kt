package com.peeknact.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.peeknact.app.data.ActionCatalog
import com.peeknact.app.data.PeekRepository
import com.peeknact.app.data.Scenarios
import com.peeknact.app.ui.AppController
import com.peeknact.app.ui.PeekApp
import com.peeknact.app.ui.Screen
import com.peeknact.app.ui.components.PeekCardContent
import com.peeknact.app.ui.components.PeekMode
import com.peeknact.app.ui.components.RadialMenuOverlay
import com.peeknact.app.ui.components.RadialState
import com.peeknact.app.ui.theme.PeekTheme
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.CompositionLocalProvider
import androidx.core.app.ActivityOptionsCompat
import org.junit.Rule
import org.junit.Test

class ScreensTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_6, theme = "android:Theme.Material.Light.NoActionBar", maxPercentDifference = 1.0)

    @Composable
    private fun App(screen: Screen? = null, dark: Boolean = false) {
        PeekTheme(dark = dark) {
            val scope = rememberCoroutineScope()
            val c = AppController(LocalContext.current, scope, SnackbarHostState())
            if (screen != null) c.push(screen)
            val owner = object : ActivityResultRegistryOwner {
                override val activityResultRegistry = object : ActivityResultRegistry() {
                    override fun <I, O> onLaunch(requestCode: Int, contract: ActivityResultContract<I, O>, input: I, options: ActivityOptionsCompat?) {}
                }
            }
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides owner) { PeekApp(c) }
        }
    }

    @Test fun shade() { PeekRepository.resetDemo(); paparazzi.snapshot { App() } }
    @Test fun shadeDark() { PeekRepository.resetDemo(); paparazzi.snapshot { App(dark = true) } }
    @Test fun triage() { PeekRepository.resetDemo(); paparazzi.snapshot { App(Screen.Triage) } }
    @Test fun customize() { paparazzi.snapshot { App(Screen.Customize) } }
    @Test fun study() { paparazzi.snapshot { App(Screen.Study) } }
    @Test fun about() { paparazzi.snapshot { App(Screen.About) } }
    @Test fun inAppMail() { PeekRepository.resetDemo(); paparazzi.snapshot { App(Screen.InApp("d1")) } }
    @Test fun inAppChat() { PeekRepository.resetDemo(); paparazzi.snapshot { App(Screen.InApp("d2")) } }

    @Composable
    private fun Card(id: String, mode: PeekMode = PeekMode.FULL) {
        PeekTheme {
            Box(Modifier.fillMaxSize().background(Color(0xFF6B7280))) {
                Surface(Modifier.align(Alignment.BottomCenter), shape = MaterialTheme.shapes.extraLarge) {
                    Column(Modifier.padding(top = 24.dp)) {
                        val item = Scenarios.demo().first { it.id == id }
                        PeekCardContent(item, mode, ActionCatalog.defaults.getValue(item.category), true, 5,
                            { _, _ -> }, { _, _ -> }, { }, { })
                    }
                }
            }
        }
    }

    @Test fun peekMail() = paparazzi.snapshot { Card("d1") }
    @Test fun peekChat() = paparazzi.snapshot { Card("d2") }
    @Test fun peekAlarm() = paparazzi.snapshot { Card("d3") }
    @Test fun peekCalendar() = paparazzi.snapshot { Card("d5") }
    @Test fun peekDelivery() = paparazzi.snapshot { Card("d6") }
    @Test fun peekPreviewOnly() = paparazzi.snapshot { Card("d8", PeekMode.PREVIEW_ONLY) }

    @Test fun radial() = paparazzi.snapshot {
        PeekTheme {
            val item = Scenarios.demo().first()
            val s = RadialState(item, ActionCatalog.defaults.getValue(item.category), Offset(540f, 900f))
            s.pointer = Offset(540f, 640f)
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) { RadialMenuOverlay(s) }
        }
    }
}
