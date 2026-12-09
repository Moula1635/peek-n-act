package com.peeknact.app.ui

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import com.peeknact.app.data.ActionCatalog
import com.peeknact.app.data.ActionId
import com.peeknact.app.data.ActionSource
import com.peeknact.app.data.InputKind
import com.peeknact.app.data.LongPressBehavior
import com.peeknact.app.data.PeekItem
import com.peeknact.app.data.PeekRepository
import com.peeknact.app.data.PeekSettings
import com.peeknact.app.data.SystemAction
import com.peeknact.app.data.TapBehavior
import com.peeknact.app.data.UndoRecord
import com.peeknact.app.study.StudyCondition
import com.peeknact.app.study.StudyLog
import com.peeknact.app.ui.components.ChipOption
import com.peeknact.app.ui.components.PeekMode
import com.peeknact.app.ui.components.RadialState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

sealed interface Screen {
    data object Shade : Screen
    data class InApp(val itemId: String) : Screen
    data object Triage : Screen
    data object Customize : Screen
    data object Study : Screen
    data object About : Screen
}

/** Owns navigation, the Peek card, the radial menu and the Undo snackbar, and routes every gesture. */
class AppController(
    private val context: Context,
    private val scope: CoroutineScope,
    val snackbar: SnackbarHostState,
    /** Set when hosted by the floating Peek activity, which finishes instead of navigating. */
    private val onExternalClose: (() -> Unit)? = null,
) {
    val stack = mutableStateListOf<Screen>(Screen.Shade)
    val current: Screen get() = stack.last()

    var peekId by mutableStateOf<String?>(null)
        private set
    var peekMode by mutableStateOf(PeekMode.FULL)
        private set
    var peekPending by mutableStateOf<ActionId?>(null)
        private set
    var radial by mutableStateOf<RadialState?>(null)
        private set
    var haptics: HapticFeedback? = null
    /** The running Triage Deck; kept here so it survives a visit to an app and back. */
    var triage: com.peeknact.app.ui.screens.TriageSession? = null
    private var snackJob: Job? = null

    private val settings get() = PeekSettings.current
    val condition: StudyCondition? get() = StudyLog.condition

    fun push(screen: Screen) { stack.add(screen) }

    fun back(): Boolean {
        if (stack.size <= 1) return false
        val top = stack.removeAt(stack.lastIndex)
        if (top is Screen.InApp) StudyLog.appClosed(top.itemId)
        if (top is Screen.Triage) triage = null
        return true
    }

    fun home() { while (stack.size > 1) back() }

    fun actionsFor(item: PeekItem): List<ActionId> =
        if (item.isLive) ActionCatalog.defaults.getValue(com.peeknact.app.data.AppCategory.OTHER)
        else settings.actionsFor(item.category)

    // ------------------------------------------------------------------ gestures

    fun onTap(item: PeekItem) {
        if (condition != null) { openApp(item); return }
        when (settings.tap) {
            TapBehavior.OPEN_APP -> openApp(item)
            TapBehavior.PEEK -> openPeek(item)
        }
    }

    fun wantsRadial(): Boolean = condition == null && settings.longPress == LongPressBehavior.RADIAL

    fun onLongPress(item: PeekItem, at: Offset) {
        buzz()
        when (condition) {
            StudyCondition.TAP_TO_OPEN -> Unit // stock Android: long-press does nothing useful
            StudyCondition.PREVIEW -> openPeek(item, PeekMode.PREVIEW_ONLY)
            StudyCondition.PEEK_ACT, StudyCondition.TRIAGE -> openPeek(item)
            null -> when (settings.longPress) {
                LongPressBehavior.PEEK -> openPeek(item)
                LongPressBehavior.TOP_ACTION -> {
                    val top = settings.topAction(item.category)
                    if (top == null || item.isLive) openPeek(item) else act(item, top, null, ActionSource.LONG_PRESS)
                }
                LongPressBehavior.RADIAL -> radial = RadialState(item, actionsFor(item).take(6), at)
            }
        }
    }

    fun onOptions(item: PeekItem) {
        if (condition == StudyCondition.PREVIEW) openPeek(item, PeekMode.PREVIEW_ONLY) else openPeek(item)
    }

    fun dragRadial(to: Offset) {
        val r = radial ?: return
        val before = r.selected
        r.pointer = to
        if (r.selected != before && r.selected != null) haptics?.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    fun releaseRadial() {
        val r = radial ?: return
        radial = null
        val sel = r.selected
        if (sel == null) { openPeek(r.item); return }
        val id = r.actions[sel]
        if (ActionCatalog.spec(id).input != InputKind.None) openPeek(r.item, pending = id)
        else act(r.item, id, null, ActionSource.RADIAL)
    }

    // ------------------------------------------------------------------ peek & app

    fun openPeek(item: PeekItem, mode: PeekMode = PeekMode.FULL, pending: ActionId? = null) {
        if (condition == StudyCondition.TAP_TO_OPEN) return
        peekMode = mode
        peekPending = pending
        peekId = item.id
        PeekRepository.markSeen(item.id)
        StudyLog.peekOpened(item.id)
    }

    fun closePeek() {
        peekId = null
        peekPending = null
        onExternalClose?.invoke()
    }

    fun openApp(item: PeekItem) {
        peekId = null
        if (item.isLive) {
            if (PeekRepository.bridge?.open(item) == true) { onExternalClose?.invoke(); return }
        }
        if (onExternalClose != null) {
            // Floating card over another app: jump into the full Peek n Act app at this item.
            context.startActivity(
                Intent(context, com.peeknact.app.MainActivity::class.java)
                    .putExtra(com.peeknact.app.MainActivity.EXTRA_OPEN_ITEM, item.id)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            )
            onExternalClose.invoke()
            return
        }
        PeekRepository.markSeen(item.id)
        StudyLog.appOpened(item.id)
        push(Screen.InApp(item.id))
    }

    // ------------------------------------------------------------------ actions

    fun act(item: PeekItem, action: ActionId, input: String?, source: ActionSource, closeCard: Boolean = true, offerUndo: Boolean = true): UndoRecord? {
        if (action == ActionId.COPY_TEXT) copy("${item.title}\n${item.body}")
        val rec = PeekRepository.perform(item.id, action, input) ?: run {
            show("Couldn't reach ${item.appLabel}. Open the app instead.", null); return null
        }
        StudyLog.action(item.id, action, source)
        buzz()
        if (closeCard && source != ActionSource.IN_APP) {
            peekId = null; peekPending = null
        }
        show(rec.message, if (offerUndo) rec else null)
        if (closeCard && onExternalClose != null) scope.launch { kotlinx.coroutines.delay(settings.undoSeconds * 1000L + 400); onExternalClose.invoke() }
        return rec
    }

    fun systemAct(item: PeekItem, action: SystemAction, reply: String?) {
        val rec = PeekRepository.performSystem(item, action, reply)
        peekId = null
        show(rec?.message ?: "${item.appLabel} didn't accept that action", null)
    }

    fun chip(item: PeekItem, option: ChipOption) {
        val text = option.entity.text
        when (option.kind) {
            ChipOption.Kind.COPY -> { copy(text); show("Copied \"$text\"", null) }
            ChipOption.Kind.OPEN_MAPS -> launch(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(text))), "No maps app found")
            ChipOption.Kind.OPEN_LINK -> launch(Intent(Intent.ACTION_VIEW, Uri.parse(if (text.startsWith("http")) text else "https://$text")), "No browser found")
            ChipOption.Kind.CALL -> launch(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + text.filter { it.isDigit() })), "No phone app found")
            ChipOption.Kind.ADD_CALENDAR -> {
                PeekRepository.note(item.id, "Added \"$text\" to calendar")
                launch(calendarIntent(item, text), "No calendar app found")
            }
            ChipOption.Kind.ADD_CALENDAR_AND_REPLY -> {
                act(item, ActionId.REPLY, "Works for me, see you $text!", ActionSource.PEEK_CARD)
                show("Replied and added \"$text\" to calendar", null)
                launch(calendarIntent(item, text), "No calendar app found")
            }
        }
    }

    private fun calendarIntent(item: PeekItem, whenText: String) =
        Intent(Intent.ACTION_INSERT).setData(CalendarContract.Events.CONTENT_URI)
            .putExtra(CalendarContract.Events.TITLE, item.title)
            .putExtra(CalendarContract.Events.DESCRIPTION, "$whenText · from ${item.sender} (added with Peek n Act)")

    private fun launch(intent: Intent, failure: String) {
        try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: ActivityNotFoundException) {
            show(failure, null)
        }
    }

    private fun copy(text: String) {
        val cm = context.getSystemService(ClipboardManager::class.java)
        cm?.setPrimaryClip(ClipData.newPlainText("Peek n Act", text))
    }

    private fun buzz() {
        if (settings.haptics) haptics?.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    /** Shows the result of an action with Undo for the user's chosen window (error recovery). */
    fun show(message: String, record: UndoRecord?) {
        snackJob?.cancel()
        snackJob = scope.launch {
            val undoable = record?.undoable == true
            val result = withTimeoutOrNull(settings.undoSeconds * 1000L) {
                snackbar.showSnackbar(message, actionLabel = if (undoable) "Undo" else null, withDismissAction = !undoable,
                    duration = SnackbarDuration.Indefinite)
            }
            if (result == SnackbarResult.ActionPerformed && record != null && undoable) {
                PeekRepository.undo(record)
                StudyLog.undo(record.before.id)
                snackbar.showSnackbar("Undone", duration = SnackbarDuration.Short)
            }
        }
    }
}
