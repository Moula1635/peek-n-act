package com.peeknact.app.data

object ActionCatalog {
    private val replySuggestions = listOf("Sounds good!", "On my way", "Thanks, will check", "Can we do tomorrow?")

    val all: Map<ActionId, ActionSpec> = listOf(
        ActionSpec(ActionId.REPLY, "Reply", "Reply sent", resolves = true,
            input = InputKind.Text("Write a reply…", replySuggestions)),
        ActionSpec(ActionId.ARCHIVE, "Archive", "Archived", resolves = true, effect = "Moves out of inbox"),
        ActionSpec(ActionId.STAR, "Star", "Starred", resolves = false),
        ActionSpec(ActionId.MARK_UNREAD, "Mark unread", "Kept unread", resolves = true),
        ActionSpec(ActionId.DELETE, "Delete", "Moved to Trash", resolves = true, destructive = true,
            effect = "Moves to Trash"),
        ActionSpec(ActionId.SNOOZE, "Snooze", "Snoozed", resolves = true,
            input = InputKind.Choice(listOf("Later today, 6 PM", "Tomorrow, 8 AM", "After my next meeting", "This weekend"))),

        ActionSpec(ActionId.REACT, "React", "Reaction sent", resolves = true, input = InputKind.Emoji),
        ActionSpec(ActionId.STAR_MESSAGE, "Star", "Message starred", resolves = false),
        ActionSpec(ActionId.MUTE, "Mute", "Chat muted for 8 h", resolves = true, destructive = true,
            effect = "No alerts from this chat for 8 hours",
            input = InputKind.Choice(listOf("8 hours", "1 week", "Always"))),
        ActionSpec(ActionId.MARK_READ, "Mark read", "Marked read", resolves = true),

        ActionSpec(ActionId.SNOOZE_ALARM, "Snooze", "Snoozed", resolves = true,
            input = InputKind.Choice(listOf("5 min", "10 min", "30 min", "After my next meeting"))),
        ActionSpec(ActionId.DISMISS, "Dismiss", "Alarm dismissed", resolves = true, destructive = true,
            effect = "Stops the alarm until next time"),
        ActionSpec(ActionId.SKIP_NEXT, "Skip next", "Next ring skipped", resolves = true),
        ActionSpec(ActionId.EDIT_TIME, "Edit time", "Alarm moved", resolves = true,
            input = InputKind.Choice(listOf("−15 min", "+15 min", "+30 min", "+1 hour"))),

        ActionSpec(ActionId.JOIN_CALL, "Join call", "Joining call", resolves = true),
        ActionSpec(ActionId.RUNNING_LATE, "Running late", "Attendees told", resolves = true,
            input = InputKind.Choice(listOf("5 min late", "10 min late", "15 min late"))),
        ActionSpec(ActionId.NAVIGATE, "Navigate", "Route opened", resolves = false),
        ActionSpec(ActionId.DISMISS_EVENT, "Dismiss", "Reminder dismissed", resolves = true),

        ActionSpec(ActionId.TRACK, "Track", "Tracking", resolves = false),
        ActionSpec(ActionId.CONTACT_DRIVER, "Message driver", "Message sent to driver", resolves = true,
            input = InputKind.Text("Message the driver…", listOf("I'm at the front door", "Please call when here", "Running 2 min late"))),
        ActionSpec(ActionId.LEAVE_INSTRUCTIONS, "Instructions", "Instructions saved", resolves = true,
            input = InputKind.Choice(listOf("Leave at door", "Hand it to me", "Leave with concierge"))),

        ActionSpec(ActionId.LIKE, "Like", "Liked", resolves = true),
        ActionSpec(ActionId.SAVE, "Save", "Saved for later", resolves = false),
        ActionSpec(ActionId.MUTE_THREAD, "Mute thread", "Thread muted", resolves = true, destructive = true,
            effect = "No more alerts from this thread"),

        ActionSpec(ActionId.SYSTEM_DISMISS, "Clear", "Cleared", resolves = true),
        ActionSpec(ActionId.SYSTEM_SNOOZE, "Snooze 1 h", "Snoozed for 1 hour", resolves = true),
        ActionSpec(ActionId.COPY_TEXT, "Copy text", "Copied", resolves = false),
    ).associateBy { it.id }

    fun spec(id: ActionId): ActionSpec = all.getValue(id)

    /** Defaults per category, from the concept doc's table. Order matters: the first is the top action. */
    val defaults: Map<AppCategory, List<ActionId>> = mapOf(
        AppCategory.MAIL to listOf(ActionId.ARCHIVE, ActionId.REPLY, ActionId.STAR, ActionId.MARK_UNREAD, ActionId.DELETE, ActionId.SNOOZE),
        AppCategory.MESSAGES to listOf(ActionId.REPLY, ActionId.REACT, ActionId.MARK_READ, ActionId.STAR_MESSAGE, ActionId.MUTE),
        AppCategory.CLOCK to listOf(ActionId.SNOOZE_ALARM, ActionId.DISMISS, ActionId.SKIP_NEXT, ActionId.EDIT_TIME),
        AppCategory.CALENDAR to listOf(ActionId.JOIN_CALL, ActionId.RUNNING_LATE, ActionId.NAVIGATE, ActionId.DISMISS_EVENT),
        AppCategory.DELIVERY to listOf(ActionId.TRACK, ActionId.CONTACT_DRIVER, ActionId.LEAVE_INSTRUCTIONS),
        AppCategory.SOCIAL to listOf(ActionId.LIKE, ActionId.REPLY, ActionId.SAVE, ActionId.MUTE_THREAD),
        AppCategory.OTHER to listOf(ActionId.SYSTEM_DISMISS, ActionId.SYSTEM_SNOOZE, ActionId.COPY_TEXT),
    )

    /** Every action a category can offer, for the customization screen's "add" list. */
    fun available(category: AppCategory): List<ActionId> = defaults.getValue(category)
}
