package com.peeknact.app.data

/**
 * On-device detection of things you can act on inside a notification's content.
 * In a shipping app this would be ML Kit Entity Extraction; regexes keep the prototype dependency-free.
 */
object EntityDetector {
    private const val DAY = "(?:Mon|Tue|Tues|Wed|Thu|Thur|Thurs|Fri|Sat|Sun)(?:day|nesday|urday|sday)?"
    private val patterns: List<Pair<EntityType, Regex>> = listOf(
        EntityType.LINK to Regex("""\b(?:https?://|www\.)\S+|\b(?:[a-z0-9-]+\.)?(?:zoom\.us|meet\.google\.com)/\S+""", RegexOption.IGNORE_CASE),
        EntityType.DATE_TIME to Regex(
            """\b(?:$DAY|tomorrow|today|tonight)(?:,)?[ \t]+(?:at[ \t]+)?\d{1,2}(?::\d{2})?\s?(?:am|pm)\b|\b\d{1,2}(?::\d{2})?\s?(?:am|pm)[ \t]+(?:$DAY|tomorrow|today)\b|\b(?:Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)[a-z]*\s+\d{1,2}\b""",
            RegexOption.IGNORE_CASE,
        ),
        EntityType.ADDRESS to Regex("""\b\d{1,5}[A-Z]?\s+(?:[A-Z][a-zA-Z]+\s){1,3}(?:St|Street|Ave|Avenue|Rd|Road|Blvd|Lane|Ln|Dr|Drive|Way|Pl|Place)\b\.?"""),
        EntityType.TRACKING to Regex("""\b(?:1Z[0-9A-Z]{16}|[A-Z]{2}\d{9}[A-Z]{2}|TBA\d{10,12})\b"""),
        EntityType.PHONE to Regex("""\(?\b\d{3}\)?[-\s.]\d{3}[-.]\d{4}\b"""),
        EntityType.CODE to Regex("""(?<![\d-])\b\d{6}\b(?![\d-])"""),
    )

    fun detect(text: String): List<DetectedEntity> {
        val found = mutableListOf<DetectedEntity>()
        val taken = mutableListOf<IntRange>()
        for ((type, regex) in patterns) {
            for (m in regex.findAll(text)) {
                if (taken.any { it.first <= m.range.last && m.range.first <= it.last }) continue
                taken += m.range
                val value = m.value.trim().trimEnd('.', ',')
                if (found.none { it.text.equals(value, ignoreCase = true) }) found += DetectedEntity(type, value)
            }
        }
        return found.take(4)
    }
}
