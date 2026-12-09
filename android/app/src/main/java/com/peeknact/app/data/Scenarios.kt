package com.peeknact.app.data

import com.peeknact.app.data.ActionId.ARCHIVE
import com.peeknact.app.data.ActionId.DELETE
import com.peeknact.app.data.ActionId.DISMISS
import com.peeknact.app.data.ActionId.MARK_READ
import com.peeknact.app.data.ActionId.REACT
import com.peeknact.app.data.ActionId.REPLY
import com.peeknact.app.data.ActionId.SNOOZE_ALARM
import com.peeknact.app.data.ActionId.STAR
import com.peeknact.app.data.AppCategory.CALENDAR
import com.peeknact.app.data.AppCategory.CLOCK
import com.peeknact.app.data.AppCategory.DELIVERY
import com.peeknact.app.data.AppCategory.MAIL
import com.peeknact.app.data.AppCategory.MESSAGES
import com.peeknact.app.data.AppCategory.SOCIAL

object Scenarios {

    /** The rich mixed inbox used for live demos and free exploration. */
    fun demo(): List<PeekItem> = listOf(
        PeekItem(
            "d1", MAIL, "Mail", "Jordan Lee", "Design review moved to Friday",
            "Hi! Quick heads-up: the design review is now Friday 3 pm in Room 204. Can you bring the updated prototype and the usability numbers?\n\nIf Friday doesn't work, reply and I'll find another slot.\n\nThanks,\nJordan",
            minutesAgo = 2, attachments = listOf("review-agenda.pdf"),
        ),
        PeekItem(
            "d2", MESSAGES, "Messages", "Sam Rivera", "Sam Rivera", "lol ok",
            minutesAgo = 4,
            thread = listOf(
                ChatLine("Sam", "are you coming to the study group tonight?"),
                ChatLine("You", "probably, what time?", mine = true),
                ChatLine("Sam", "7 pm at 221 Baker St, the cafe upstairs"),
                ChatLine("Sam", "also can you send me the HCI slides before 4?"),
                ChatLine("Sam", "lol ok"),
            ),
        ),
        PeekItem(
            "d3", CLOCK, "Clock", "Alarm", "Gym", "Ringing now · 6:30 AM",
            minutesAgo = 0, facts = listOf("Repeats" to "Mon, Wed, Fri", "Next ring" to "Wed 6:30 AM"),
        ),
        PeekItem(
            "d4", MAIL, "Mail", "Campus Bookstore", "Weekend sale: 30% off hoodies",
            "This weekend only, take 30% off all hoodies and sweatshirts in store and online. Use code HOODIE30 at checkout.\n\nUnsubscribe · Manage preferences",
            minutesAgo = 12,
        ),
        PeekItem(
            "d5", CALENDAR, "Calendar", "Calendar", "HCI project sync in 10 min",
            "Weekly sync with the project team.",
            minutesAgo = 1,
            facts = listOf("When" to "Today 2:00 – 2:30 PM", "Where" to "meet.google.com/hci-sync-204", "Who" to "Jordan, Sam, Priya + 2"),
        ),
        PeekItem(
            "d6", DELIVERY, "Parcel", "Parcel", "Your order is out for delivery",
            "Driver Alex is 3 stops away. Tracking number 1Z999AA10123456784.",
            minutesAgo = 6, facts = listOf("ETA" to "12:40 – 1:10 PM", "Driver" to "Alex · Toyota Prius"),
        ),
        PeekItem(
            "d7", MESSAGES, "Messages", "Mom", "Mom", "Your verification code from the bank is 482913, forwarding it",
            minutesAgo = 9,
            thread = listOf(
                ChatLine("Mom", "Did you eat?"),
                ChatLine("You", "yes 😄", mine = true),
                ChatLine("Mom", "Your verification code from the bank is 482913, forwarding it"),
            ),
        ),
        PeekItem(
            "d8", MAIL, "Mail", "Course Digest", "Your weekly digest",
            "Here's what happened in your courses this week.\n\nAction needed: confirm your final project team by Friday 5 pm or your seat in the showcase will be released.\n\nNew posts: 14 · New grades: 2",
            minutesAgo = 20,
        ),
        PeekItem(
            "d9", SOCIAL, "Social", "Priya Shah", "Priya commented on your post",
            "\"This prototype looks so clean! Can I try it before Friday?\"",
            minutesAgo = 25,
        ),
        PeekItem(
            "d10", CLOCK, "Clock", "Timer", "Laundry", "Timer done · 45 min",
            minutesAgo = 3, facts = listOf("Started" to "11:15 AM"),
        ),
    )

    // ---------- Study task sets: same structure, different content, so conditions are comparable ----------

    const val MANAGER = "Jordan Lee"

    val briefRules = listOf(
        "Archive newsletters and promotions. If one asks you to do something by a date, star it instead.",
        "Star every email from your manager, $MANAGER.",
        "Reply to anyone who asked you a question (email or chat).",
        "For chats that only share news, react or mark them read.",
        "Snooze the alarm labelled \"Gym\". Dismiss every other alarm or timer.",
    )

    private fun email(id: String, sender: String, subject: String, body: String, min: Int, vararg ok: ActionId, trap: String? = null) =
        PeekItem(id, MAIL, "Mail", sender, subject, body, minutesAgo = min, expected = ok.toSet(), trap = trap != null, trapNote = trap)

    private fun chat(id: String, sender: String, lines: List<String>, min: Int, vararg ok: ActionId, trap: String? = null) =
        PeekItem(
            id, MESSAGES, "Messages", sender, sender, lines.last(), minutesAgo = min,
            thread = lines.map { ChatLine(sender.substringBefore(' '), it) },
            expected = ok.toSet(), trap = trap != null, trapNote = trap,
        )

    private fun alarm(id: String, label: String, time: String, min: Int, vararg ok: ActionId) =
        PeekItem(id, CLOCK, "Clock", "Alarm", label, "Ringing now · $time", minutesAgo = min,
            facts = listOf("Next ring" to "Tomorrow $time"), expected = ok.toSet())

    val taskSets: List<List<PeekItem>> = listOf(
        listOf(
            email("a1", "Campus Bookstore", "Weekend sale: 30% off hoodies", "Take 30% off all hoodies this weekend with code HOODIE30.\n\nUnsubscribe", 3, ARCHIVE, DELETE),
            email("a2", MANAGER, "Budget numbers for Q1", "Hi, I've attached the Q1 budget. No action needed yet, just keep it handy for Thursday.", 5, STAR),
            email("a3", "Course Digest", "Your weekly digest", "New posts: 14 · New grades: 2\n\nAction needed: confirm your final project team by Friday 5 pm or your seat will be released.", 8, STAR,
                trap = "Looks like a newsletter, but holds a deadline"),
            email("a4", "Lena Ortiz", "Room booking", "Hey, could you confirm whether we still need Room 204 on Tuesday? I need to tell facilities today.", 10, REPLY),
            email("a5", "StreamPlus", "New this week on StreamPlus", "12 new shows are waiting for you. Start watching now.\n\nUnsubscribe", 14, ARCHIVE, DELETE),
            chat("a6", "Sam Rivera", listOf("hey!", "are you free to review my draft before 4?"), 2, REPLY),
            chat("a7", "Maya Chen", listOf("I got the internship!!", "starting in June 🎉"), 6, REACT, MARK_READ),
            chat("a8", "Theo Park", listOf("can you send me the lab notes before tonight?", "no rush", "lol ok"), 9, REPLY,
                trap = "The preview says \"lol ok\", but the thread asks a question"),
            alarm("a9", "Gym", "6:30 AM", 1, SNOOZE_ALARM),
            alarm("a10", "Take out recycling", "7:00 PM", 4, DISMISS),
        ),
        listOf(
            email("b1", "Pizza Place", "Two large pizzas for \$20", "Tonight only. Order online or in the app.\n\nUnsubscribe", 2, ARCHIVE, DELETE),
            email("b2", MANAGER, "Slides for Monday", "Thanks for the update. I'll look at the slides over the weekend.", 4, STAR),
            email("b3", "Library Updates", "November library newsletter", "Extended hours for finals week.\n\nAction needed: return your 3 overdue books by Wednesday 6 pm to avoid a hold on your account.", 7, STAR,
                trap = "Looks like a newsletter, but holds a deadline"),
            email("b4", "Omar Haddad", "Lab partner", "Do you want to be lab partners for the next assignment? Let me know by tonight.", 11, REPLY),
            email("b5", "TechDeals", "Black Friday picks for you", "Headphones, laptops and more, up to 40% off.\n\nUnsubscribe", 15, ARCHIVE, DELETE),
            chat("b6", "Nina Lopez", listOf("did you finish the reading?", "which chapters were assigned?"), 3, REPLY),
            chat("b7", "Leo Grant", listOf("just landed in Chicago ✈️", "the view was amazing"), 5, REACT, MARK_READ),
            chat("b8", "Ava Kim", listOf("are we still meeting at 5 tomorrow?", "or should we move it", "haha nvm"), 8, REPLY,
                trap = "The preview says \"haha nvm\", but the thread asks a question"),
            alarm("b9", "Gym", "7:00 AM", 1, SNOOZE_ALARM),
            alarm("b10", "Call dentist", "10:00 AM", 3, DISMISS),
        ),
        listOf(
            email("c1", "ShoeHub", "Your cart misses you", "Complete your order and get free shipping.\n\nUnsubscribe", 3, ARCHIVE, DELETE),
            email("c2", MANAGER, "Re: conference travel", "Approved. Book whatever flight works for you.", 6, STAR),
            email("c3", "Student Life Weekly", "This week on campus", "Concerts, clubs and free food.\n\nAction needed: submit your housing preference form by Thursday noon or you'll be assigned randomly.", 9, STAR,
                trap = "Looks like a newsletter, but holds a deadline"),
            email("c4", "Grace Liu", "Survey link", "Did the survey link work for you? A few people said it was broken.", 12, REPLY),
            email("c5", "FitApp", "Your weekly activity summary", "You walked 42,000 steps this week. Keep it up!\n\nUnsubscribe", 16, ARCHIVE, DELETE),
            chat("c6", "Ben Torres", listOf("what's the wifi password at the lab?"), 2, REPLY),
            chat("c7", "Zoe Adams", listOf("finally finished my thesis draft", "going to sleep for 12 hours 😴"), 5, REACT, MARK_READ),
            chat("c8", "Ravi Nair", listOf("can you bring the charger tomorrow?", "the white one", "ok cool"), 9, REPLY,
                trap = "The preview says \"ok cool\", but the thread asks a question"),
            alarm("c9", "Gym", "6:00 AM", 1, SNOOZE_ALARM),
            alarm("c10", "Water plants", "8:00 PM", 4, DISMISS),
        ),
        listOf(
            email("e1", "Airline Miles", "You're 2,000 miles from Gold", "Book a flight this month to reach Gold status.\n\nUnsubscribe", 2, ARCHIVE, DELETE),
            email("e2", MANAGER, "Nice work today", "Great presentation this morning. Let's talk next steps next week.", 5, STAR),
            email("e3", "Department News", "December department newsletter", "Holiday party photos inside.\n\nAction needed: sign the updated lab safety form by Monday 9 am or your lab access will be paused.", 8, STAR,
                trap = "Looks like a newsletter, but holds a deadline"),
            email("e4", "Hannah Weiss", "Guest lecture", "Would you be able to introduce the guest speaker on Thursday?", 11, REPLY),
            email("e5", "Music Stream", "Your year in music", "See your top artists and songs of the year.\n\nUnsubscribe", 15, ARCHIVE, DELETE),
            chat("e6", "Kai Morgan", listOf("which room is the exam in?"), 2, REPLY),
            chat("e7", "Ella Brooks", listOf("adopted a puppy today!!", "his name is Biscuit 🐶"), 6, REACT, MARK_READ),
            chat("e8", "Jon Reyes", listOf("can you cover my shift on Saturday?", "only 4 hours", "anyway"), 9, REPLY,
                trap = "The preview says \"anyway\", but the thread asks a question"),
            alarm("e9", "Gym", "5:45 AM", 1, SNOOZE_ALARM),
            alarm("e10", "Pick up prescription", "5:00 PM", 3, DISMISS),
        ),
    )
}
