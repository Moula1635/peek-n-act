package com.peeknact.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.peeknact.app.data.ActionSource
import com.peeknact.app.data.PeekRepository
import com.peeknact.app.data.PeekSettings
import com.peeknact.app.study.StudyLog
import com.peeknact.app.ui.components.PeekCardContent
import com.peeknact.app.ui.components.RadialMenuOverlay
import com.peeknact.app.ui.screens.AboutScreen
import com.peeknact.app.ui.screens.CustomizeScreen
import com.peeknact.app.ui.screens.InAppScreen
import com.peeknact.app.ui.screens.ShadeScreen
import com.peeknact.app.ui.screens.StudyScreen
import com.peeknact.app.ui.screens.TriageScreen

@Composable
fun PeekApp(controller: AppController) {
    controller.haptics = LocalHapticFeedback.current
    BackHandler(enabled = controller.stack.size > 1) { controller.back() }

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .countTaps(),
    ) {
        AnimatedContent(
            targetState = controller.current,
            transitionSpec = {
                val forward = targetState != Screen.Shade
                if (forward) (slideInHorizontally(tween(260)) { it / 3 } + fadeIn(tween(200))) togetherWith fadeOut(tween(150))
                else fadeIn(tween(200)) togetherWith (slideOutHorizontally(tween(220)) { it / 3 } + fadeOut(tween(180)))
            },
            label = "screen",
        ) { screen ->
            when (screen) {
                Screen.Shade -> ShadeScreen(controller)
                is Screen.InApp -> InAppScreen(controller, screen.itemId)
                Screen.Triage -> TriageScreen(controller)
                Screen.Customize -> CustomizeScreen(controller)
                Screen.Study -> StudyScreen(controller)
                Screen.About -> AboutScreen(controller)
            }
        }

        controller.radial?.let { RadialMenuOverlay(it) }

        SnackbarHost(
            controller.snackbar,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(12.dp),
        ) { data -> Snackbar(data, shape = MaterialTheme.shapes.medium) }

        PeekSheetHost(controller)
    }
}

/** The Peek card as a Material bottom sheet: in thumb reach, with room for the full content. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeekSheetHost(controller: AppController) {
    val id = controller.peekId ?: return
    val demo by PeekRepository.items.collectAsState()
    val live by PeekRepository.live.collectAsState()
    val settings by PeekSettings.state.collectAsState()
    val item = demo.firstOrNull { it.id == id } ?: live.firstOrNull { it.id == id }
    LaunchedEffect(item == null) { if (item == null) controller.closePeek() }
    if (item == null) return
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = { controller.closePeek() },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        scrimColor = Color.Black.copy(alpha = 0.4f),
    ) {
        PeekCardContent(
            item = item,
            mode = controller.peekMode,
            actions = controller.actionsFor(item),
            showChips = settings.showChips && StudyLog.condition == null,
            undoSeconds = settings.undoSeconds,
            initialPending = controller.peekPending,
            onAction = { a, input -> controller.act(item, a, input, ActionSource.PEEK_CARD) },
            onSystemAction = { sa, reply -> controller.systemAct(item, sa, reply) },
            onChip = { controller.chip(item, it) },
            onOpenApp = { controller.openApp(item) },
            modifier = Modifier.navigationBarsPadding().countTaps(),
        )
    }
}

/** Counts every touch for the study's "taps per notification" measure, without consuming it. */
fun Modifier.countTaps(): Modifier = this.pointerInput(Unit) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        StudyLog.tap()
    }
}
