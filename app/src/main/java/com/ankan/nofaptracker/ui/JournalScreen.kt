package com.ankan.nofaptracker.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ankan.nofaptracker.DAY_MS
import com.ankan.nofaptracker.JournalEntry
import com.ankan.nofaptracker.dayKey
import com.ankan.nofaptracker.MOODS
import com.ankan.nofaptracker.TAGS
import com.ankan.nofaptracker.TrackerState
import com.ankan.nofaptracker.dailyPrompt
import com.ankan.nofaptracker.formatDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JournalScreen(
    state: TrackerState,
    onAdd: (Int, String, List<String>) -> Unit,
    onDelete: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    var mood by remember { mutableIntStateOf(4) }
    var text by remember { mutableStateOf("") }
    val tags = remember { mutableStateListOf<String>() }
    var openMs by remember { mutableStateOf<Long?>(null) }
    val recent = state.journal.take(7).reversed().map { it.mood }
    val avg = if (recent.isEmpty()) 0.0 else recent.average()
    var filter by remember { mutableIntStateOf(0) }
    val allAvg = if (state.journal.isEmpty()) 0.0 else state.journal.map { it.mood }.average()
    val nowMs = System.currentTimeMillis()
    val writtenDays = state.journal.map { dayKey(it.ms) }.toSet()
    var streak = 0
    var off = if (dayKey(nowMs) in writtenDays) 0 else 1
    while (off < 400 && dayKey(nowMs - off * DAY_MS) in writtenDays) { streak++; off++ }
    val topTag = state.journal.flatMap { it.tags }.filter { it != "Check-in" }
        .groupingBy { it }.eachCount().maxByOrNull { it.value }?.key
    val shown = if (filter == 0) state.journal else state.journal.filter { it.mood == filter }

    Column(
        modifier.verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(Modifier.enter(0)) { ScreenTitle("Journal", "Track your mood and reflect") }

        AppCard(Modifier.enter(1)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Caps("Mood trend")
                if (recent.size >= 2) Caps(if (avg >= 3.5) "Trending up" else "Steady", color = cs.primary)
            }
            Spacer(Modifier.height(10.dp))
            if (recent.size >= 2) MoodTrend(recent)
            else Text("Add a couple of entries to see your trend.", color = cs.onSurfaceVariant, fontSize = 13.sp)
        }

        Row(Modifier.fillMaxWidth().enter(2), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            JournalStat("${state.journal.size}", "Entries", Modifier.weight(1f))
            JournalStat(if (state.journal.isEmpty()) "-" else "%.1f".format(allAvg), "Avg mood / 5", Modifier.weight(1f))
            JournalStat("$streak", if (streak == 1) "Day streak" else "Days streak", Modifier.weight(1f))
        }
        if (topTag != null) {
            Text("Most common feeling tag: $topTag", fontSize = 12.5.sp, color = cs.onSurfaceVariant, modifier = Modifier.padding(start = 2.dp))
        }

        AppCard(Modifier.enter(3)) {
            Caps("Today's prompt")
            Spacer(Modifier.height(6.dp))
            Text(dailyPrompt(), fontWeight = FontWeight.SemiBold, lineHeight = 22.sp)
            Spacer(Modifier.height(10.dp))
            PButton("Write about this", { text = dailyPrompt() + "\n" }, kind = BtnKind.Secondary)
        }

        AppCard(Modifier.enter(4)) {
            Text("How are you feeling?", fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MOODS.forEach { m ->
                    MoodButton(m.value, m.label, mood == m.value, { mood = m.value }, Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(12.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TAGS.forEach { t ->
                    SageChip(t, t in tags, { if (t in tags) tags.remove(t) else tags.add(t) })
                }
            }
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = text, onValueChange = { text = it },
                modifier = Modifier.fillMaxWidth().height(130.dp),
                placeholder = { Text("Write your thoughts (optional)") }
            )
            Spacer(Modifier.height(12.dp))
            PButton("Save entry", {
                onAdd(mood, text, tags.toList())
                text = ""
                tags.clear()
            }, Modifier.fillMaxWidth())
        }

        Caps(
            if (filter == 0) "${state.journal.size} entries" else "${shown.size} of ${state.journal.size} entries",
            Modifier.padding(start = 2.dp, top = 4.dp)
        )
        if (state.journal.isNotEmpty()) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SageChip("All", filter == 0, { filter = 0 })
                MOODS.forEach { m -> SageChip(m.label, filter == m.value, { filter = m.value }) }
            }
        }
        if (shown.isEmpty()) {
            Text(
                if (state.journal.isEmpty()) "No entries yet. Your first one takes less than a minute." else "No entries with this mood.",
                color = cs.onSurfaceVariant, modifier = Modifier.padding(vertical = 10.dp)
            )
        }
        shown.forEach { e ->
            EntryCard(e, openMs == e.ms, { openMs = if (openMs == e.ms) null else e.ms }, { onDelete(e.ms) })
        }
    }
}

@Composable
private fun JournalStat(value: String, label: String, modifier: Modifier) {
    AppCard(modifier) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun MoodButton(value: Int, label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val cs = MaterialTheme.colorScheme
    val edge by animateColorAsState(if (selected) cs.primary else cs.surfaceVariant, tween(250), label = "me")
    val lift by animateFloatAsState(if (selected) -8f else 0f, spring(dampingRatio = 0.5f), label = "ml")
    Column(
        modifier.graphicsLayer { translationY = lift }.clip(RoundedCornerShape(12.dp))
            .border(1.5.dp, edge, RoundedCornerShape(12.dp))
            .pressClick(onClick).padding(vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AppIcon(moodIcon(value), size = 26.dp, tint = if (selected) cs.primary else cs.onSurfaceVariant)
        Text(label, fontSize = 11.sp, color = if (selected) cs.primary else cs.onSurfaceVariant)
    }
}

@Composable
private fun MoodTrend(moods: List<Int>) {
    val cs = MaterialTheme.colorScheme
    val coral = LocalSage.current.coral
    var go by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { go = true }
    val p by animateFloatAsState(if (go) 1f else 0f, tween(1300), label = "trend")
    val line = cs.primary
    val n = moods.size
    Canvas(Modifier.fillMaxWidth().height(80.dp)) {
        val padX = 8.dp.toPx()
        val w = size.width - padX * 2
        val pts = moods.mapIndexed { i, m ->
            Offset(padX + w * i / (n - 1), size.height - 8.dp.toPx() - (m - 1) / 4f * (size.height - 16.dp.toPx()))
        }
        val upto = p * (n - 1)
        for (i in 0 until n - 1) {
            if (upto <= i) break
            val t = (upto - i).coerceAtMost(1f)
            drawLine(line, pts[i], lerp(pts[i], pts[i + 1], t), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
        }
        pts.forEachIndexed { i, o ->
            if (i <= upto) drawCircle(if (i == n - 1) coral else line, 4.5.dp.toPx(), o)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EntryCard(e: JournalEntry, open: Boolean, onClick: () -> Unit, onDelete: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val m = MOODS.firstOrNull { it.value == e.mood } ?: MOODS[2]
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(cs.surface).border(1.dp, cs.surfaceVariant, shape)
            .pressClick(onClick).animateContentSize().padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AppIcon(moodIcon(m.value), size = 28.dp, tint = cs.primary)
        Column(Modifier.weight(1f)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(m.label, fontWeight = FontWeight.Bold)
                Text(formatDate(e.ms), fontSize = 12.sp, color = cs.onSurfaceVariant)
            }
            if (e.note.isNotBlank()) {
                Text(
                    e.note, modifier = Modifier.padding(top = 4.dp),
                    maxLines = if (open) Int.MAX_VALUE else 2, overflow = TextOverflow.Ellipsis
                )
            }
            if (e.tags.isNotEmpty()) {
                FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    e.tags.forEach { t ->
                        Text(
                            t, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = cs.primary,
                            modifier = Modifier.clip(RoundedCornerShape(50)).background(cs.primary.copy(alpha = 0.14f))
                                .padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Filled.Delete, contentDescription = "Delete entry", tint = cs.onSurfaceVariant)
        }
    }
}
