package com.peeknact.app.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.peeknact.app.study.LatinSquare
import com.peeknact.app.study.StudyCondition
import com.peeknact.app.study.StudyLog
import com.peeknact.app.study.TrialResult
import com.peeknact.app.ui.AppController
import com.peeknact.app.ui.Screen
import com.peeknact.app.ui.components.SectionLabel
import com.peeknact.app.ui.theme.Positive

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudyScreen(c: AppController) {
    val session by StudyLog.session.collectAsState()
    val last by StudyLog.lastTrial.collectAsState()
    val results by StudyLog.results.collectAsState()
    val prefs by StudyLog.preferences.collectAsState()
    val context = LocalContext.current
    var briefFor by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Study mode") },
                navigationIcon = {
                    IconButton(onClick = { if (last == null) c.back() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { pad ->
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = pad.calculateTopPadding(), bottom = 48.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            val s = session
            when {
                last != null -> item { ConfidencePanel(last!!) { StudyLog.recordConfidence(it) } }
                s == null -> item { SetupPanel { StudyLog.begin(it) } }
                s.done && s.participant !in prefs -> item {
                    PreferencePanel { StudyLog.recordPreference(s.participant, it) }
                }
                else -> item {
                    Panel {
                        Text("Participant ${s.participant}", style = MaterialTheme.typography.titleMedium)
                        Text("Order from a balanced Latin square. Each task uses a different but equivalent set of 10 notifications.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(12.dp))
                        s.order.forEachIndexed { i, cond ->
                            val done = i in s.finishedPositions
                            val next = !s.done && i == s.position
                            Row(
                                Modifier.fillMaxWidth()
                                    .background(if (next) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface, MaterialTheme.shapes.medium)
                                    .clickable(enabled = !done) { StudyLog.select(i) }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(Modifier.size(32.dp).background(MaterialTheme.colorScheme.surfaceVariant, CircleShape), contentAlignment = Alignment.Center) {
                                    Text(cond.code, fontWeight = FontWeight.Bold)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("Task ${i + 1}: ${cond.title}", style = MaterialTheme.typography.titleSmall)
                                    Text(cond.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (done) Icon(Icons.Rounded.CheckCircle, "Done", tint = Positive)
                            }
                            Spacer(Modifier.height(6.dp))
                        }
                        Spacer(Modifier.height(6.dp))
                        if (!s.done) {
                            Button(onClick = { briefFor = true }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                                Icon(Icons.Rounded.PlayArrow, null); Spacer(Modifier.width(6.dp))
                                Text("Start task ${s.position + 1}: ${s.condition.title}")
                            }
                        } else {
                            Text("Session complete. Thank the participant!", style = MaterialTheme.typography.titleSmall, color = Positive)
                        }
                        TextButton(onClick = { StudyLog.endSession() }, modifier = Modifier.align(Alignment.End)) {
                            Text(if (s.done) "Next participant" else "End session")
                        }
                    }
                }
            }

            if (results.isNotEmpty()) {
                item {
                    SectionLabel("Results by condition (${results.map { it.participant }.distinct().size} participants)") {
                        Row {
                            TextButton(onClick = {
                                val send = Intent(Intent.ACTION_SEND).setType("text/csv")
                                    .putExtra(Intent.EXTRA_SUBJECT, "Peek n Act study results")
                                    .putExtra(Intent.EXTRA_TEXT, StudyLog.exportCsv())
                                context.startActivity(Intent.createChooser(send, "Export results"))
                            }) { Icon(Icons.Rounded.Download, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text("Export CSV") }
                        }
                    }
                }
                item { SummaryTable(results) }
                item { SectionLabel("All trials") }
                item { TrialTable(results) }
                item {
                    TextButton(onClick = { confirmClear = true }) { Text("Delete all study data", color = MaterialTheme.colorScheme.error) }
                }
            }
            item {
                Text(
                    "Measures from the proposal: completion time, taps per notification, app switches, accidental openings (opened an app and left without acting), decision accuracy with trap items, undos, confidence and preference.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (briefFor) {
        AlertDialog(
            onDismissRequest = { briefFor = false },
            title = { Text("Task ${(session?.position ?: 0) + 1}: ${session?.condition?.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(session?.condition?.description ?: "", fontWeight = FontWeight.SemiBold)
                    Text("Handle every notification. Rules:")
                    com.peeknact.app.data.Scenarios.briefRules.forEachIndexed { i, r -> Text("${i + 1}. $r") }
                    Text("Tap \"I'm done\" at the top when finished. Timing starts when you press Start.",
                        style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = {
                    briefFor = false
                    StudyLog.startTrial()
                    c.triage = null
                    c.home()
                    if (StudyLog.condition == StudyCondition.TRIAGE) c.push(Screen.Triage)
                }) { Text("Start") }
            },
            dismissButton = { TextButton(onClick = { briefFor = false }) { Text("Cancel") } },
        )
    }
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Delete all study data?") },
            text = { Text("This removes every saved trial from this phone. Export first if you need it.") },
            confirmButton = { TextButton(onClick = { StudyLog.clearAll(); confirmClear = false }) { Text("Delete", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun SetupPanel(onStart: (Int) -> Unit) {
    var participant by remember { mutableIntStateOf(1) }
    Panel {
        Text("Run the within-subject study", style = MaterialTheme.typography.titleMedium)
        Text("Each participant does the same kind of task in all four conditions. The app counterbalances the order, swaps in an equivalent task set each time, and logs every measure.",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Participant", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            FilledTonalIconButton(onClick = { if (participant > 1) participant-- }) { Icon(Icons.Rounded.Remove, "Previous") }
            Text("$participant", style = MaterialTheme.typography.titleLarge, modifier = Modifier.width(48.dp), textAlign = TextAlign.Center)
            FilledTonalIconButton(onClick = { participant++ }) { Icon(Icons.Rounded.Add, "Next") }
        }
        Spacer(Modifier.height(8.dp))
        Text("Order: " + LatinSquare.order(participant).joinToString(" → ") { "${it.code} ${it.title}" },
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(16.dp))
        Button(onClick = { onStart(participant) }, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Start session") }
        Spacer(Modifier.height(12.dp))
        HorizontalDivider()
        Spacer(Modifier.height(12.dp))
        StudyCondition.entries.forEach {
            Text("${it.code} · ${it.title}", style = MaterialTheme.typography.titleSmall)
            Text(it.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp))
        }
    }
}

@Composable
private fun ConfidencePanel(r: TrialResult, onRate: (Int) -> Unit) {
    Panel {
        Text("Task complete", style = MaterialTheme.typography.titleMedium)
        Text("${r.condition.code} · ${r.condition.title}", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(16.dp))
        Text("How confident are you that you handled every notification correctly?", style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            (1..5).forEach { n ->
                FilledTonalButton(onClick = { onRate(n) }, modifier = Modifier.size(56.dp), contentPadding = PaddingValues(0.dp)) {
                    Text("$n", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
            Text("Not at all", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            Text("Completely", style = MaterialTheme.typography.bodySmall)
        }
        Text("(For the facilitator: ${r.durationMs / 1000} s, ${r.appOpens} app opens, ${r.correct}/${r.total} correct.)",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 16.dp))
    }
}

@Composable
private fun PreferencePanel(onDone: (List<StudyCondition>) -> Unit) {
    val ranking = remember { mutableStateListOf<StudyCondition>() }
    Panel {
        Text("Which way did you prefer?", style = MaterialTheme.typography.titleMedium)
        Text("Tap the conditions from favourite to least favourite.", style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        StudyCondition.entries.forEach { cond ->
            val rank = ranking.indexOf(cond)
            Row(
                Modifier.fillMaxWidth().clickable { if (rank >= 0) ranking.remove(cond) else ranking.add(cond) }.padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(32.dp).background(if (rank >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant, CircleShape),
                    contentAlignment = Alignment.Center) {
                    Text(if (rank >= 0) "${rank + 1}" else "", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(12.dp))
                Text("${cond.code} · ${cond.title}", style = MaterialTheme.typography.bodyLarge)
            }
        }
        Button(onClick = { onDone(ranking.toList()) }, enabled = ranking.size == StudyCondition.entries.size,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("Save ranking") }
    }
}

@Composable
private fun SummaryTable(results: List<TrialResult>) {
    val by = results.groupBy { it.condition }
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            TableRow(listOf("Cond.", "Time", "Taps/item", "App opens", "Accuracy", "Traps"), header = true)
            StudyCondition.entries.forEach { cond ->
                val rs = by[cond] ?: return@forEach
                fun avg(f: (TrialResult) -> Number) = rs.map { f(it).toDouble() }.average()
                TableRow(listOf(
                    cond.code,
                    "%.0f s".format(avg { it.durationMs } / 1000),
                    "%.1f".format(avg { it.tapsPerItem }),
                    "%.1f".format(avg { it.appOpens }),
                    "%.0f%%".format(avg { it.accuracyPct }),
                    "${rs.sumOf { it.trapsCorrect }}/${rs.sumOf { it.trapsTotal }}",
                ))
            }
        }
    }
}

@Composable
private fun TrialTable(results: List<TrialResult>) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(16.dp)) {
            TableRow(listOf("P", "Cond.", "Time", "Taps", "Opens", "Accid.", "Correct", "Undos", "Conf."), header = true, width = 58)
            results.forEach { r ->
                TableRow(listOf("${r.participant}", r.condition.code, "${r.durationMs / 1000}s", "${r.taps}", "${r.appOpens}",
                    "${r.accidentalOpens}", "${r.correct}/${r.total}", "${r.undos}", "${r.confidence}"), width = 58)
            }
        }
    }
}

@Composable
private fun TableRow(cells: List<String>, header: Boolean = false, width: Int = 0) {
    Row(Modifier.padding(vertical = 4.dp)) {
        cells.forEach {
            Text(
                it, style = if (header) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodyMedium,
                color = if (header) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                modifier = if (width > 0) Modifier.width(width.dp) else Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun Panel(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxWidth().padding(16.dp), content = content)
    }
}
