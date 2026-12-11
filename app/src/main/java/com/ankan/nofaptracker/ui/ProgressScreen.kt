package com.ankan.nofaptracker.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ankan.nofaptracker.DAY_MS
import com.ankan.nofaptracker.MILESTONES
import com.ankan.nofaptracker.TrackerState
import com.ankan.nofaptracker.dayKey
import com.ankan.nofaptracker.formatDate
import com.ankan.nofaptracker.rankFor
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun ProgressScreen(state: TrackerState, now: Long, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val current = state.startMs?.let { now - it } ?: 0L
    val best = maxOf(state.bestMs, current)
    val total = state.history.sumOf { it.endMs - it.startMs } + current
    val currentDays = current / DAY_MS

    val dayList = (6 downTo 0).map { i ->
        val c = Calendar.getInstance()
        c.timeInMillis = now
        c.add(Calendar.DAY_OF_YEAR, -i)
        c.timeInMillis
    }
    val values = dayList.map { ms ->
        val ids = state.completions[dayKey(ms)] ?: emptySet()
        if (state.tasks.isEmpty()) 0f else state.tasks.count { it.id in ids }.toFloat() / state.tasks.size
    }
    val labels = dayList.map { SimpleDateFormat("EEE", Locale.getDefault()).format(Date(it)) }

    LazyColumn(
        modifier,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { ScreenTitle("Progress", "Rank: ${rankFor(currentDays)}") }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Stat("${best / DAY_MS}", "Best streak", Modifier.weight(1f))
                Stat("${total / DAY_MS}", "Clean days", Modifier.weight(1f))
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Stat("${state.history.size}", "Resets", Modifier.weight(1f))
                Stat("${state.urges}", "Urges beaten", Modifier.weight(1f))
            }
        }
        item {
            AppCard {
                Text("Task completion (last 7 days)", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(14.dp))
                WeekChart(values)
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth()) {
                    labels.forEach {
                        Text(
                            it, modifier = Modifier.weight(1f), textAlign = TextAlign.Center,
                            fontSize = 11.sp, color = cs.onSurfaceVariant
                        )
                    }
                }
            }
        }
        item { SectionTitle("Milestones") }
        items(MILESTONES) { m ->
            val done = currentDays >= m
            AppCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(if (m == 1) "1 day" else "$m days", fontWeight = FontWeight.SemiBold)
                    Text(
                        if (done) "Achieved" else "${(currentDays * 100 / m)}%",
                        color = if (done) cs.primary else cs.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(10.dp))
                AppProgressBar((currentDays.toFloat() / m).coerceIn(0f, 1f), color = if (done) cs.primary else Amber)
            }
        }
        item { SectionTitle("History") }
        if (state.history.isEmpty()) {
            item { Label("No resets yet. Keep going!") }
        } else {
            items(state.history.reversed()) { r ->
                AppCard {
                    Text("${(r.endMs - r.startMs) / DAY_MS}-day streak ended", fontWeight = FontWeight.SemiBold)
                    Label(formatDate(r.endMs) + if (r.reason.isNotBlank()) "  •  ${r.reason}" else "")
                }
            }
        }
    }
}

@Composable
private fun Stat(value: String, label: String, modifier: Modifier) {
    AppCard(modifier) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
            Label(label)
        }
    }
}

@Composable
private fun WeekChart(values: List<Float>) {
    val track = MaterialTheme.colorScheme.surfaceVariant
    val accent = MaterialTheme.colorScheme.primary
    Canvas(Modifier.fillMaxWidth().height(110.dp).padding(horizontal = 4.dp)) {
        val n = values.size
        val gap = 10.dp.toPx()
        val bw = (size.width - gap * (n - 1)) / n
        values.forEachIndexed { i, v ->
            val x = i * (bw + gap)
            val h = maxOf(v * size.height, 6.dp.toPx())
            drawRoundRect(track, Offset(x, 0f), Size(bw, size.height), CornerRadius(14f, 14f))
            drawRoundRect(accent, Offset(x, size.height - h), Size(bw, h), CornerRadius(14f, 14f))
        }
    }
}
