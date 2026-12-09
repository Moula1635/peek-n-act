package com.peeknact.app.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Where an action was started from, for the study log. */
enum class ActionSource { PEEK_CARD, TRIAGE, RADIAL, LONG_PRESS, IN_APP, SYSTEM_SHADE }

data class UndoRecord(
    val before: PeekItem,
    val message: String,
    val action: ActionId,
    val undoable: Boolean = true,
)

/** Runs actions on real notifications. Implemented by the NotificationListenerService while it is connected. */
interface LiveBridge {
    fun runSystemAction(item: PeekItem, action: SystemAction, reply: String?): Boolean
    fun dismiss(item: PeekItem)
    fun snooze(item: PeekItem, millis: Long)
    fun open(item: PeekItem): Boolean
}

object PeekRepository {
    private val _items = MutableStateFlow(Scenarios.demo())
    val items: StateFlow<List<PeekItem>> = _items.asStateFlow()

    private val _live = MutableStateFlow<List<PeekItem>>(emptyList())
    val live: StateFlow<List<PeekItem>> = _live.asStateFlow()

    @Volatile var bridge: LiveBridge? = null

    fun load(list: List<PeekItem>) { _items.value = list }
    fun resetDemo() = load(Scenarios.demo())

    fun get(id: String): PeekItem? = _items.value.firstOrNull { it.id == id } ?: _live.value.firstOrNull { it.id == id }

    fun upsertLive(item: PeekItem) = _live.update { list -> listOf(item) + list.filterNot { it.id == item.id } }
    fun removeLive(id: String) = _live.update { list -> list.filterNot { it.id == id } }
    fun clearLive() { _live.value = emptyList() }

    fun markSeen(id: String) = mutate(id) { it.copy(unread = false) }

    /** Runs [action] on the item and returns what is needed to undo it. */
    fun perform(id: String, action: ActionId, input: String? = null): UndoRecord? {
        val before = get(id) ?: return null
        val spec = ActionCatalog.spec(action)
        if (before.isLive) return performLive(before, action, input)

        val message = describe(spec, before, input)
        mutate(id) { item ->
            var next = item.copy(lastAction = action, outcome = message)
            when (action) {
                ActionId.STAR, ActionId.STAR_MESSAGE -> next = next.copy(starred = !item.starred)
                ActionId.REACT -> next = next.copy(reaction = input ?: "👍", unread = false)
                ActionId.MUTE, ActionId.MUTE_THREAD -> next = next.copy(muted = true)
                ActionId.MARK_READ -> next = next.copy(unread = false)
                ActionId.MARK_UNREAD -> next = next.copy(unread = true)
                ActionId.REPLY -> if (item.thread.isNotEmpty() && input != null) {
                    next = next.copy(thread = item.thread + ChatLine("You", input, mine = true), unread = false)
                }
                else -> Unit
            }
            if (spec.resolves) next.copy(state = ItemState.HANDLED) else next
        }
        return UndoRecord(before, message, action)
    }

    private fun performLive(item: PeekItem, action: ActionId, input: String?): UndoRecord? {
        val bridge = bridge ?: return null
        when (action) {
            ActionId.SYSTEM_DISMISS -> bridge.dismiss(item)
            ActionId.SYSTEM_SNOOZE -> bridge.snooze(item, 60 * 60 * 1000L)
            ActionId.COPY_TEXT -> Unit // copied by the UI
            else -> Unit
        }
        if (ActionCatalog.spec(action).resolves) removeLive(item.id)
        return UndoRecord(item, ActionCatalog.spec(action).done, action, undoable = false)
    }

    /** Runs one of the real app's own actions (its PendingIntent / RemoteInput). */
    fun performSystem(item: PeekItem, action: SystemAction, reply: String?): UndoRecord? {
        val ok = bridge?.runSystemAction(item, action, reply) ?: false
        if (!ok) return null
        val msg = if (reply != null) "Reply sent" else "${action.label} done"
        return UndoRecord(item, msg, ActionId.SYSTEM_DISMISS, undoable = false)
    }

    fun undo(record: UndoRecord) {
        if (!record.undoable) return
        mutate(record.before.id) { record.before }
    }

    /** Called when a Peek card's detected-content chip runs a chained action. */
    fun note(id: String, outcome: String) = mutate(id) { it.copy(outcome = outcome) }

    private fun mutate(id: String, f: (PeekItem) -> PeekItem) {
        _items.update { list -> list.map { if (it.id == id) f(it) else it } }
        _live.update { list -> list.map { if (it.id == id) f(it) else it } }
    }

    private fun describe(spec: ActionSpec, item: PeekItem, input: String?): String = when (spec.id) {
        ActionId.STAR, ActionId.STAR_MESSAGE -> if (item.starred) "Star removed" else spec.done
        ActionId.REPLY -> "Reply sent to ${item.sender.substringBefore(' ')}"
        ActionId.REACT -> "Reacted ${input ?: "👍"}"
        ActionId.SNOOZE, ActionId.SNOOZE_ALARM -> "Snoozed · ${input ?: "10 min"}"
        ActionId.MUTE -> "Muted for ${input ?: "8 hours"}"
        ActionId.EDIT_TIME -> "Alarm moved ${input ?: "+15 min"}"
        ActionId.RUNNING_LATE -> "Told attendees: ${input ?: "10 min late"}"
        ActionId.LEAVE_INSTRUCTIONS -> "Driver note: ${input ?: "Leave at door"}"
        else -> spec.done
    }
}
