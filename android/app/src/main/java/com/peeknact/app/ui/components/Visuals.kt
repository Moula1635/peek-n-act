package com.peeknact.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.rounded.AccessAlarm
import androidx.compose.material.icons.rounded.AddReaction
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AlarmOff
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.MarkEmailUnread
import androidx.compose.material.icons.rounded.Message
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.peeknact.app.data.ActionId
import com.peeknact.app.data.AppCategory
import com.peeknact.app.data.EntityType

fun AppCategory.color(): Color = when (this) {
    AppCategory.MAIL -> Color(0xFFE5484D)
    AppCategory.MESSAGES -> Color(0xFF12A594)
    AppCategory.CLOCK -> Color(0xFF6E56CF)
    AppCategory.CALENDAR -> Color(0xFF3E63DD)
    AppCategory.DELIVERY -> Color(0xFFF76B15)
    AppCategory.SOCIAL -> Color(0xFFD6409F)
    AppCategory.OTHER -> Color(0xFF6B7280)
}

fun AppCategory.icon(): ImageVector = when (this) {
    AppCategory.MAIL -> Icons.Rounded.Mail
    AppCategory.MESSAGES -> Icons.Rounded.ChatBubble
    AppCategory.CLOCK -> Icons.Rounded.Alarm
    AppCategory.CALENDAR -> Icons.Rounded.CalendarMonth
    AppCategory.DELIVERY -> Icons.Rounded.LocalShipping
    AppCategory.SOCIAL -> Icons.Rounded.People
    AppCategory.OTHER -> Icons.Rounded.Apps
}

fun ActionId.icon(): ImageVector = when (this) {
    ActionId.REPLY -> Icons.AutoMirrored.Rounded.Reply
    ActionId.ARCHIVE -> Icons.Rounded.Archive
    ActionId.STAR, ActionId.STAR_MESSAGE -> Icons.Rounded.Star
    ActionId.MARK_UNREAD -> Icons.Rounded.MarkEmailUnread
    ActionId.DELETE -> Icons.Rounded.Delete
    ActionId.SNOOZE -> Icons.Rounded.Schedule
    ActionId.REACT -> Icons.Rounded.AddReaction
    ActionId.MUTE, ActionId.MUTE_THREAD -> Icons.Rounded.NotificationsOff
    ActionId.MARK_READ -> Icons.Rounded.DoneAll
    ActionId.SNOOZE_ALARM -> Icons.Rounded.Snooze
    ActionId.DISMISS -> Icons.Rounded.AlarmOff
    ActionId.SKIP_NEXT -> Icons.Rounded.SkipNext
    ActionId.EDIT_TIME -> Icons.Rounded.AccessAlarm
    ActionId.JOIN_CALL -> Icons.Rounded.Videocam
    ActionId.RUNNING_LATE -> Icons.Rounded.Timer
    ActionId.NAVIGATE -> Icons.Rounded.Navigation
    ActionId.DISMISS_EVENT -> Icons.Rounded.Clear
    ActionId.TRACK -> Icons.Rounded.LocationOn
    ActionId.CONTACT_DRIVER -> Icons.Rounded.Message
    ActionId.LEAVE_INSTRUCTIONS -> Icons.Rounded.EditNote
    ActionId.LIKE -> Icons.Rounded.Favorite
    ActionId.SAVE -> Icons.Rounded.Bookmark
    ActionId.SYSTEM_DISMISS -> Icons.Rounded.Clear
    ActionId.SYSTEM_SNOOZE -> Icons.Rounded.Snooze
    ActionId.COPY_TEXT -> Icons.Rounded.ContentCopy
}

fun EntityType.icon(): ImageVector = when (this) {
    EntityType.DATE_TIME -> Icons.Rounded.Event
    EntityType.ADDRESS -> Icons.Rounded.LocationOn
    EntityType.CODE -> Icons.Rounded.Pin
    EntityType.LINK -> Icons.Rounded.Link
    EntityType.TRACKING -> Icons.Rounded.QrCode2
    EntityType.PHONE -> Icons.Rounded.Phone
}

@Composable
fun AppBadge(category: AppCategory, size: Dp = 36.dp, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(size)
            .background(category.color(), RoundedCornerShape(size * 0.3f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(category.icon(), null, tint = Color.White, modifier = Modifier.size(size * 0.55f))
    }
}

@Composable
fun Avatar(name: String, color: Color, size: Dp = 40.dp, modifier: Modifier = Modifier) {
    Box(modifier.size(size).background(color.copy(alpha = 0.16f), CircleShape), contentAlignment = Alignment.Center) {
        Text(
            name.split(' ').filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() },
            color = color, fontWeight = FontWeight.SemiBold, fontSize = (size.value * 0.38f).sp,
        )
    }
}

fun minutesLabel(min: Int): String = when {
    min <= 0 -> "now"
    min < 60 -> "$min min"
    else -> "${min / 60} h"
}


fun Modifier.clipRounded(radius: Dp = 16.dp): Modifier = this.clip(RoundedCornerShape(radius))
