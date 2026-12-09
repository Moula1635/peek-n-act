package com.peeknact.app.data

/** The kind of app a notification comes from. Each category has its own default quick actions. */
enum class AppCategory(val label: String, val appName: String) {
    MAIL("Email", "Mail"),
    MESSAGES("Chat", "Messages"),
    CLOCK("Alarm & timer", "Clock"),
    CALENDAR("Calendar", "Calendar"),
    DELIVERY("Delivery & rides", "Parcel"),
    SOCIAL("Social", "Social"),
    OTHER("Other apps", "App");
}

/** How an action collects input before it runs. */
sealed interface InputKind {
    data object None : InputKind
    data class Text(val hint: String, val suggestions: List<String>) : InputKind
    data class Choice(val options: List<String>) : InputKind
    data object Emoji : InputKind
}

enum class ActionId {
    // Mail
    REPLY, ARCHIVE, STAR, MARK_UNREAD, DELETE, SNOOZE,
    // Messages
    REACT, STAR_MESSAGE, MUTE, MARK_READ,
    // Clock
    SNOOZE_ALARM, DISMISS, SKIP_NEXT, EDIT_TIME,
    // Calendar
    JOIN_CALL, RUNNING_LATE, NAVIGATE, DISMISS_EVENT,
    // Delivery
    TRACK, CONTACT_DRIVER, LEAVE_INSTRUCTIONS,
    // Social
    LIKE, SAVE, MUTE_THREAD,
    // Real notifications from other apps
    SYSTEM_DISMISS, SYSTEM_SNOOZE, COPY_TEXT,
}

/**
 * A quick action. [resolves] = the notification leaves the shade afterwards
 * (Archive, Delete). Non-resolving actions (Star) keep it, marked.
 */
data class ActionSpec(
    val id: ActionId,
    val label: String,
    val done: String,
    val resolves: Boolean,
    val destructive: Boolean = false,
    val effect: String? = null,
    val input: InputKind = InputKind.None,
)

data class ChatLine(val from: String, val text: String, val mine: Boolean = false)

/** A system-provided action on a real notification (from another app). */
data class SystemAction(val index: Int, val label: String, val acceptsReply: Boolean)

enum class ItemState { ACTIVE, HANDLED }

data class PeekItem(
    val id: String,
    val category: AppCategory,
    val appLabel: String,
    val sender: String,
    val title: String,
    val body: String,
    val minutesAgo: Int = 0,
    val thread: List<ChatLine> = emptyList(),
    /** Extra facts the Peek card shows: alarm time, location, ETA, attendees. */
    val facts: List<Pair<String, String>> = emptyList(),
    val attachments: List<String> = emptyList(),
    val starred: Boolean = false,
    val unread: Boolean = true,
    val muted: Boolean = false,
    val reaction: String? = null,
    val state: ItemState = ItemState.ACTIVE,
    val outcome: String? = null,
    val lastAction: ActionId? = null,
    // Study bookkeeping
    val expected: Set<ActionId> = emptySet(),
    val trap: Boolean = false,
    val trapNote: String? = null,
    // Real notifications (NotificationListenerService)
    val isLive: Boolean = false,
    val packageName: String? = null,
    val systemActions: List<SystemAction> = emptyList(),
) {
    val fullText: String get() = buildString {
        append(title).append('\n').append(body)
        thread.forEach { append('\n').append(it.text) }
        facts.forEach { append('\n').append(it.second) }
    }
}

enum class EntityType { DATE_TIME, ADDRESS, CODE, LINK, TRACKING, PHONE }

data class DetectedEntity(val type: EntityType, val text: String)
