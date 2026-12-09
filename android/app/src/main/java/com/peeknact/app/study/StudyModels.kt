package com.peeknact.app.study

enum class StudyCondition(val code: String, val title: String, val description: String) {
    TAP_TO_OPEN("A", "Tap-to-open", "Stock behavior. Tap a notification to open its app, act there, come back."),
    PREVIEW("B", "Long-press preview", "Long-press shows the full item, but the only action is Open app."),
    PEEK_ACT("C", "Peek-and-act", "Long-press or ⋯ opens the Peek card with the full item and your actions."),
    TRIAGE("D", "Triage Deck", "Work through every notification as a stack of Peek cards."),
}

/** Williams-balanced Latin square for 4 conditions: each condition appears once per position and follows every other once. */
object LatinSquare {
    private val rows = listOf(
        listOf(0, 1, 3, 2),
        listOf(1, 2, 0, 3),
        listOf(2, 3, 1, 0),
        listOf(3, 0, 2, 1),
    )

    fun order(participant: Int): List<StudyCondition> =
        rows[((participant - 1).mod(4))].map { StudyCondition.entries[it] }
}

data class TrialResult(
    val participant: Int,
    val position: Int,
    val condition: StudyCondition,
    val taskSet: Int,
    val durationMs: Long,
    val taps: Int,
    val appOpens: Int,
    val accidentalOpens: Int,
    val peeks: Int,
    val actions: Int,
    val undos: Int,
    val correct: Int,
    val total: Int,
    val trapsCorrect: Int,
    val trapsTotal: Int,
    val confidence: Int,
) {
    val accuracyPct: Int get() = if (total == 0) 0 else correct * 100 / total
    val tapsPerItem: Double get() = if (total == 0) 0.0 else taps.toDouble() / total

    fun csv(): String = listOf(
        participant, position, condition.code, condition.title, taskSet + 1, durationMs, taps, appOpens,
        accidentalOpens, peeks, actions, undos, correct, total, trapsCorrect, trapsTotal, confidence,
    ).joinToString(",")

    companion object {
        const val CSV_HEADER = "participant,position,condition,condition_name,task_set,duration_ms,taps,app_opens," +
            "accidental_opens,peeks,actions,undos,correct,total,traps_correct,traps_total,confidence"
    }
}

data class LogEvent(val tMs: Long, val type: String, val itemId: String?, val detail: String)
