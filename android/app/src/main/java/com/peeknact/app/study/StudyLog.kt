package com.peeknact.app.study

import android.content.Context
import android.os.SystemClock
import com.peeknact.app.data.ActionId
import com.peeknact.app.data.ActionSource
import com.peeknact.app.data.PeekRepository
import com.peeknact.app.data.Scenarios
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

data class StudySession(
    val participant: Int,
    val order: List<StudyCondition>,
    val position: Int = 0,
    val running: Boolean = false,
    val startedAt: Long = 0L,
    val finishedPositions: Set<Int> = emptySet(),
) {
    val condition: StudyCondition get() = order[position]
    val taskSet: Int get() = position
    val done: Boolean get() = finishedPositions.size == order.size
}

/**
 * Logs everything the proposal measures: time, taps, app switches, accidental opens,
 * decisions and their accuracy, undos and confidence. Results are appended to a CSV in app storage.
 */
object StudyLog {
    private val _session = MutableStateFlow<StudySession?>(null)
    val session: StateFlow<StudySession?> = _session.asStateFlow()

    private val _results = MutableStateFlow<List<TrialResult>>(emptyList())
    val results: StateFlow<List<TrialResult>> = _results.asStateFlow()

    private val _lastTrial = MutableStateFlow<TrialResult?>(null)
    val lastTrial: StateFlow<TrialResult?> = _lastTrial.asStateFlow()

    private val events = mutableListOf<LogEvent>()
    private var taps = 0
    private var appOpens = 0
    private var accidental = 0
    private var peeks = 0
    private var actions = 0
    private var undos = 0
    private val actedInApp = mutableSetOf<String>()
    private var csvFile: File? = null
    private var eventsFile: File? = null

    val isRunning: Boolean get() = _session.value?.running == true
    val condition: StudyCondition? get() = _session.value?.takeIf { it.running }?.condition

    fun init(context: Context) {
        csvFile = File(context.filesDir, "peek_study_results.csv")
        eventsFile = File(context.filesDir, "peek_study_events.csv")
        prefFile = File(context.filesDir, "peek_study_preferences.csv")
        val f = csvFile!!
        if (f.exists()) {
            _results.value = f.readLines().drop(1).mapNotNull(::parse)
        }
    }

    fun begin(participant: Int) {
        _session.value = StudySession(participant, LatinSquare.order(participant))
    }

    fun select(position: Int) {
        _session.value = _session.value?.copy(position = position)
    }

    fun startTrial() {
        val s = _session.value ?: return
        PeekRepository.load(Scenarios.taskSets[s.taskSet % Scenarios.taskSets.size])
        events.clear(); taps = 0; appOpens = 0; accidental = 0; peeks = 0; actions = 0; undos = 0
        actedInApp.clear()
        _session.value = s.copy(running = true, startedAt = SystemClock.elapsedRealtime())
        log("trial_start", null, s.condition.code)
    }

    fun abortTrial() {
        val s = _session.value ?: return
        _session.value = s.copy(running = false)
        PeekRepository.resetDemo()
    }

    /** Ends the running trial and scores it; the confidence rating is added by [recordConfidence]. */
    fun finishTrial(): TrialResult? {
        val s = _session.value ?: return null
        if (!s.running) return null
        val duration = SystemClock.elapsedRealtime() - s.startedAt
        val items = PeekRepository.items.value
        val correct = items.count { it.lastAction != null && it.lastAction in it.expected }
        val traps = items.filter { it.trap }
        val result = TrialResult(
            participant = s.participant, position = s.position + 1, condition = s.condition, taskSet = s.taskSet,
            durationMs = duration, taps = taps, appOpens = appOpens, accidentalOpens = accidental, peeks = peeks,
            actions = actions, undos = undos, correct = correct, total = items.size,
            trapsCorrect = traps.count { it.lastAction != null && it.lastAction in it.expected },
            trapsTotal = traps.size, confidence = 0,
        )
        log("trial_end", null, "correct=$correct/${items.size}")
        _lastTrial.value = result
        _session.value = s.copy(running = false)
        return result
    }

    fun recordConfidence(rating: Int) {
        val r = _lastTrial.value?.copy(confidence = rating) ?: return
        _lastTrial.value = null
        _results.value = _results.value + r
        csvFile?.let { f ->
            if (!f.exists()) f.writeText(TrialResult.CSV_HEADER + "\n")
            f.appendText(r.csv() + "\n")
        }
        eventsFile?.let { f ->
            if (!f.exists()) f.writeText("participant,condition,t_ms,type,item,detail\n")
            f.appendText(events.joinToString("") { "${r.participant},${r.condition.code},${it.tMs},${it.type},${it.itemId ?: ""},\"${it.detail}\"\n" })
        }
        val s = _session.value ?: return
        val finished = s.finishedPositions + s.position
        val next = (0 until s.order.size).firstOrNull { it !in finished } ?: s.position
        _session.value = s.copy(finishedPositions = finished, position = next)
        PeekRepository.resetDemo()
    }

    private val _preferences = MutableStateFlow<Map<Int, List<StudyCondition>>>(emptyMap())
    val preferences: StateFlow<Map<Int, List<StudyCondition>>> = _preferences.asStateFlow()
    private var prefFile: File? = null

    /** Final preference ranking, best first. */
    fun recordPreference(participant: Int, ranking: List<StudyCondition>) {
        _preferences.value = _preferences.value + (participant to ranking)
        prefFile?.let { f ->
            if (!f.exists()) f.writeText("participant,rank1,rank2,rank3,rank4\n")
            f.appendText("$participant," + ranking.joinToString(",") { it.code } + "\n")
        }
    }

    fun endSession() { _session.value = null; PeekRepository.resetDemo() }

    fun clearAll() {
        _results.value = emptyList()
        _preferences.value = emptyMap()
        csvFile?.delete(); eventsFile?.delete(); prefFile?.delete()
    }

    fun exportCsv(): String = buildString {
        append(TrialResult.CSV_HEADER).append('\n')
        _results.value.forEach { append(it.csv()).append('\n') }
        if (_preferences.value.isNotEmpty()) {
            append("\nparticipant,rank1,rank2,rank3,rank4\n")
            _preferences.value.forEach { (p, r) -> append(p).append(',').append(r.joinToString(",") { it.code }).append('\n') }
        }
        eventsFile?.takeIf { it.exists() }?.let { append("\n").append(it.readText()) }
    }

    // ---- event hooks (no-ops outside a running trial) ----
    fun tap() { if (isRunning) taps++ }
    fun peekOpened(id: String) { if (isRunning) { peeks++; log("peek", id, "") } }
    fun appOpened(id: String) { if (isRunning) { appOpens++; log("app_open", id, "") } }
    fun appClosed(id: String) {
        if (!isRunning) return
        if (id !in actedInApp) { accidental++; log("app_close_no_action", id, "") } else log("app_close", id, "")
    }
    fun action(id: String, action: ActionId, source: ActionSource) {
        if (!isRunning) return
        actions++
        if (source == ActionSource.IN_APP) actedInApp += id
        log("action", id, "${action.name}/${source.name}")
    }
    fun undo(id: String) { if (isRunning) { undos++; log("undo", id, "") } }

    private fun log(type: String, id: String?, detail: String) {
        val start = _session.value?.startedAt ?: 0L
        events += LogEvent(SystemClock.elapsedRealtime() - start, type, id, detail)
    }

    private fun parse(line: String): TrialResult? = runCatching {
        val p = line.split(',')
        TrialResult(
            participant = p[0].toInt(), position = p[1].toInt(),
            condition = StudyCondition.entries.first { it.code == p[2] }, taskSet = p[4].toInt() - 1,
            durationMs = p[5].toLong(), taps = p[6].toInt(), appOpens = p[7].toInt(), accidentalOpens = p[8].toInt(),
            peeks = p[9].toInt(), actions = p[10].toInt(), undos = p[11].toInt(), correct = p[12].toInt(),
            total = p[13].toInt(), trapsCorrect = p[14].toInt(), trapsTotal = p[15].toInt(), confidence = p[16].toInt(),
        )
    }.getOrNull()
}
