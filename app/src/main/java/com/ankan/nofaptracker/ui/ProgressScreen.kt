package com.ankan.nofaptracker.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ankan.nofaptracker.DAY_MS
import com.ankan.nofaptracker.HELPS
import com.ankan.nofaptracker.MILESTONES
import com.ankan.nofaptracker.wordingFor
import com.ankan.nofaptracker.TRIGGERS
import com.ankan.nofaptracker.TrackerState
import com.ankan.nofaptracker.badges
import com.ankan.nofaptracker.dayKey
import com.ankan.nofaptracker.formatDate
import com.ankan.nofaptracker.hourOf
import com.ankan.nofaptracker.rankFor
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun ProgressScreen(state: TrackerState, now: Long, modifier: Modifier = Modifier) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val current = state.startMs?.let { now - it } ?: 0L
    val days = current / DAY_MS
    Column(
        modifier.verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(Modifier.enter(0)) { ScreenTitle("Progress", "Rank: ${rankFor(days)}") }
        Box(Modifier.enter(1)) { SegControl(listOf("Overview", "Calendar", "Insights", "Badges"), tab, { tab = it }) }
        Crossfade(targetState = tab, animationSpec = tween(300), label = "progressTab") { t ->
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (t) {
                    0 -> Overview(state, now, current)
                    1 -> CalendarTab(state, now, current)
                    2 -> Insights(state)
                    else -> BadgesTab(state, now, days.toInt())
                }
            }
        }
    }
}

@Composable
private fun Tile(value: String, label: String, modifier: Modifier) {
    AppCard(modifier) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
            Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun TileRow(a: Pair<String, String>, b: Pair<String, String>, c: Pair<String, String>) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Tile(a.first, a.second, Modifier.weight(1f))
        Tile(b.first, b.second, Modifier.weight(1f))
        Tile(c.first, c.second, Modifier.weight(1f))
    }
}

private val ROAD = listOf(
    1 to ("Fresh start" to "Day one is the hardest. You did it."),
    3 to ("Energy picks up" to "Many people report steadier energy and sleep."),
    7 to ("Clearer focus" to "Temptations get easier to spot and handle."),
    14 to ("Mood evens out" to "More confidence and calmer days."),
    30 to ("Habits feel natural" to "New routines stick without force."),
    90 to ("New baseline" to "The old habit loses its grip.")
)

@Composable
private fun ReportRow(label: String, value: String, delta: Int, unit: String) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = cs.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(value, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
            Text(
                when {
                    delta > 0 -> "+$delta$unit"
                    delta < 0 -> "$delta$unit"
                    else -> "same"
                },
                fontSize = 12.sp, fontWeight = FontWeight.Bold,
                color = if (delta >= 0) cs.primary else LocalSage.current.coral
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Overview(state: TrackerState, now: Long, current: Long) {
    val cs = MaterialTheme.colorScheme
    val days = current / DAY_MS
    val best = maxOf(state.bestMs, current) / DAY_MS
    TileRow("$days" to "Current", "$best" to "Best", "${state.history.size}" to "Resets")

    fun taskAvg(from: Int): Int {
        if (state.tasks.isEmpty()) return 0
        val vals = (from until from + 7).map { o ->
            val ids = state.completions[dayKey(now - o * DAY_MS)] ?: emptySet()
            state.tasks.count { it.id in ids }.toFloat() / state.tasks.size
        }
        return (vals.average() * 100).toInt()
    }
    val tasksNow = taskAvg(0)
    val tasksPrev = taskAvg(7)
    val urgesNow = state.urgeLog.count { it.ms > now - 7 * DAY_MS }
    val urgesPrev = state.urgeLog.count { it.ms > now - 14 * DAY_MS && it.ms <= now - 7 * DAY_MS }
    val notesNow = state.journal.count { it.ms > now - 7 * DAY_MS }
    val notesPrev = state.journal.count { it.ms > now - 14 * DAY_MS && it.ms <= now - 7 * DAY_MS }
    AppCard {
        Caps("Weekly report")
        Spacer(Modifier.height(10.dp))
        ReportRow("Task completion", "$tasksNow%", tasksNow - tasksPrev, "%")
        ReportRow(wordingFor(state.challengeMode).winTitle, "$urgesNow", urgesNow - urgesPrev, "")
        ReportRow("Journal entries", "$notesNow", notesNow - notesPrev, "")
        Spacer(Modifier.height(6.dp))
        Text("Compared with the 7 days before.", fontSize = 12.sp, color = cs.onSurfaceVariant)
    }

    val dayList = (6 downTo 0).map { now - it * DAY_MS }
    val values = dayList.map { ms ->
        val ids = state.completions[dayKey(ms)] ?: emptySet()
        if (state.tasks.isEmpty()) 0f else state.tasks.count { it.id in ids }.toFloat() / state.tasks.size
    }
    val labels = dayList.mapIndexed { i, ms ->
        if (i == 6) "Today" else SimpleDateFormat("EEE", Locale.getDefault()).format(Date(ms))
    }
    AppCard {
        Text("Task completion (last 7 days)", fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth().height(130.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            values.forEachIndexed { i, v -> Bar(v, labels[i], i, cs.primary) }
        }
    }

    AppCard {
        Caps("Milestones")
        Spacer(Modifier.height(10.dp))
        val nx = MILESTONES.firstOrNull { it > days }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MILESTONES.forEach { m ->
                val reached = m <= days
                val isNext = m == nx
                Text(
                    "$m ${if (m == 1) "day" else "days"}", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold,
                    color = when { reached -> cs.onPrimary; isNext -> cs.primary; else -> cs.onSurfaceVariant },
                    modifier = Modifier.clip(RoundedCornerShape(50))
                        .background(if (reached) cs.primary else cs.surface)
                        .border(1.dp, if (reached) cs.primary else if (isNext) cs.primary else cs.surfaceVariant, RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
        }
    }

    AppCard {
        Caps("The road ahead")
        Spacer(Modifier.height(12.dp))
        val nextNode = ROAD.firstOrNull { it.first > days }?.first
        ROAD.forEachIndexed { i, (d, text) ->
            val reached = d <= days
            val dot = if (reached) cs.primary else cs.surfaceVariant
            val line = cs.surfaceVariant
            Row(
                Modifier.fillMaxWidth().drawBehind {
                    if (i < ROAD.lastIndex) {
                        drawLine(line, Offset(7.dp.toPx(), 18.dp.toPx()), Offset(7.dp.toPx(), size.height), 2.dp.toPx())
                    }
                }.padding(bottom = if (i < ROAD.lastIndex) 14.dp else 0.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    Modifier.padding(top = 3.dp).size(14.dp).clip(CircleShape).background(if (reached) dot else cs.surface)
                        .border(2.dp, if (reached || d == nextNode) cs.primary else cs.surfaceVariant, CircleShape)
                )
                Column {
                    Text("Day $d · ${text.first}", fontWeight = FontWeight.Bold)
                    Text(text.second, fontSize = 12.5.sp, color = cs.onSurfaceVariant)
                }
            }
        }
    }

    Caps("History", Modifier.padding(start = 2.dp, top = 4.dp))
    if (state.history.isEmpty()) {
        Text("No resets yet. Keep going!", color = cs.onSurfaceVariant)
    } else {
        state.history.reversed().forEach { h ->
            val len = (h.endMs - h.startMs) / DAY_MS
            AppCard {
                Text("$len-day streak ended", fontWeight = FontWeight.Bold)
                Text(
                    formatDate(h.endMs) + if (h.reason.isNotBlank()) " · ${h.reason}" else "",
                    fontSize = 13.sp, color = cs.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun RowScope.Bar(value: Float, label: String, index: Int, color: androidx.compose.ui.graphics.Color) {
    var go by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { go = true }
    val h by animateDpAsState(
        if (go) (value * 100f).dp.coerceAtLeast(3.dp) else 3.dp,
        tween(700, delayMillis = index * 70), label = "bar$index"
    )
    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
        Box(Modifier.fillMaxWidth().height(h).clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 3.dp, bottomEnd = 3.dp)).background(color))
        Spacer(Modifier.height(6.dp))
        Text(label, fontSize = 10.sp, maxLines = 1, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun Dp.coerceAtLeast(min: Dp): Dp = if (this < min) min else this

@Composable
private fun CalendarTab(state: TrackerState, now: Long, current: Long) {
    val cs = MaterialTheme.colorScheme
    val days = current / DAY_MS
    val startKey = state.startMs?.let { dayKey(it) }
    val relapseKeys = state.history.map { dayKey(it.endMs) }.toSet()
    val dataStart = (state.history.map { it.startMs } + listOfNotNull(state.startMs)).minOrNull()
    val dataKey = dataStart?.let { dayKey(it) }

    // 0 = no data, 1 = clean, 2 = reset
    val dates = (34 downTo 0).map { now - it * DAY_MS }
    val status = dates.map { ms ->
        val k = dayKey(ms)
        when {
            k in relapseKeys -> 2
            startKey != null && k >= startKey -> 1
            state.history.any { k >= dayKey(it.startMs) && k <= dayKey(it.endMs) } -> 1
            else -> 0
        }
    }
    val firstDow = Calendar.getInstance().apply { timeInMillis = dates.first() }.get(Calendar.DAY_OF_WEEK) - 1
    val cells: List<Int?> = List(firstDow) { null } + status.indices.toList()
    val padded = cells + List((7 - cells.size % 7) % 7) { null }

    AppCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Caps("Last 35 days")
            Text("$days day streak", color = cs.primary, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            "SMTWTFS".forEach { Text(it.toString(), Modifier.weight(1f), fontSize = 10.sp, textAlign = TextAlign.Center, color = cs.onSurfaceVariant) }
        }
        Spacer(Modifier.height(6.dp))
        padded.chunked(7).forEachIndexed { r, week ->
            Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                week.forEachIndexed { c, idx ->
                    if (idx == null) {
                        Spacer(Modifier.weight(1f).aspectRatio(1f))
                    } else {
                        CalCell(status[idx], idx == status.lastIndex, r * 7 + c, Modifier.weight(1f))
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Legend(cs.primary, "Good day"); Legend(cs.error, "Reset"); Legend(cs.surfaceVariant, "No data")
        }
    }

    val clean = status.count { it == 1 }
    val bad = status.count { it == 2 }
    val pct = if (clean + bad == 0) 0 else clean * 100 / (clean + bad)
    val total = state.history.sumOf { (it.endMs - it.startMs) / DAY_MS } + days
    val avg = total / (state.history.size + 1)
    TileRow("$pct%" to "Good days", "$avg" to "Avg streak", "$total" to "Total days")
    if (dataKey == null) {
        Text("Start your journey to fill the calendar.", color = cs.onSurfaceVariant, fontSize = 13.sp)
    }
}

@Composable
private fun Legend(color: androidx.compose.ui.graphics.Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(color))
        Spacer(Modifier.width(5.dp))
        Text(text, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun CalCell(status: Int, today: Boolean, index: Int, modifier: Modifier) {
    val cs = MaterialTheme.colorScheme
    var go by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { go = true }
    val s by animateFloatAsState(
        if (go) 1f else 0f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow), label = "cell$index"
    )
    val color = when (status) {
        1 -> cs.primary
        2 -> cs.error
        else -> cs.surfaceVariant.copy(alpha = 0.5f)
    }
    Box(
        modifier.aspectRatio(1f).graphicsLayer { scaleX = s; scaleY = s }
            .clip(RoundedCornerShape(8.dp)).background(color)
            .then(if (today) Modifier.border(2.dp, cs.onSurface, RoundedCornerShape(8.dp)) else Modifier)
    )
}

private fun hourLabel(h: Int): String {
    val x = ((h % 24) + 24) % 24
    return when {
        x == 0 -> "12am"
        x < 12 -> "${x}am"
        x == 12 -> "12pm"
        else -> "${x - 12}pm"
    }
}

@Composable
private fun Insights(state: TrackerState) {
    val cs = MaterialTheme.colorScheme
    val log = state.urgeLog
    if (log.isEmpty()) {
        AppCard {
            Text("Nothing logged yet", fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(
                "Tap the win button on Home and add details. Insights will show when your urges hit, what triggers them and what helps.",
                color = cs.onSurfaceVariant, lineHeight = 21.sp
            )
        }
        return
    }
    val blocks = IntArray(8)
    log.forEach { blocks[hourOf(it.ms) / 3]++ }
    val mx = blocks.max()
    val peak = blocks.indexOf(mx)

    AppCard {
        Caps("Your pattern", color = cs.primary)
        Spacer(Modifier.height(6.dp))
        Text(
            "Most struggles hit between ${hourLabel(peak * 3)} and ${hourLabel(peak * 3 + 3)}. " +
                "Try keeping your phone away from you after ${hourLabel(peak * 3 - 1)}.",
            fontWeight = FontWeight.SemiBold, lineHeight = 22.sp
        )
    }
    AppCard {
        Text("Struggles by time of day", fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth().height(120.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            blocks.forEachIndexed { i, v ->
                Bar(v.toFloat() / mx, hourLabel(i * 3), i, if (i == peak) cs.error else cs.primary)
            }
        }
    }
    CountCard("Top triggers", TRIGGERS, log.map { it.trigger })
    CountCard("What helped", HELPS, log.map { it.help })
}

@Composable
private fun CountCard(title: String, names: List<String>, picks: List<Int>) {
    val cs = MaterialTheme.colorScheme
    val counts = names.indices.map { i -> picks.count { it == i } }
    val mx = (counts.maxOrNull() ?: 0).coerceAtLeast(1)
    AppCard {
        Text(title, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        names.indices.sortedByDescending { counts[it] }.forEach { i ->
            Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(names[i], fontSize = 13.sp, modifier = Modifier.width(104.dp), maxLines = 1)
                Box(Modifier.weight(1f)) { AppProgressBar(counts[i].toFloat() / mx) }
                Text("${counts[i]}", fontSize = 13.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.width(30.dp))
            }
        }
        if (counts.all { it == 0 }) Text("Nothing picked yet.", fontSize = 12.sp, color = cs.onSurfaceVariant)
    }
}

@Composable
private fun BadgesTab(state: TrackerState, now: Long, days: Int) {
    val cs = MaterialTheme.colorScheme
    val doneIds = state.completions[dayKey(now)] ?: emptySet()
    val perfect = state.tasks.isNotEmpty() && state.tasks.all { it.id in doneIds }
    val list = badges(state, days, perfect)
    AppCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Caps("Unlocked")
                Text("${list.count { it.unlocked }} / ${list.size}", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
            }
            AppIcon(IconTrophy, size = 38.dp, tint = LocalSage.current.gold)
        }
    }
    list.chunked(2).forEachIndexed { r, pair ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            pair.forEachIndexed { c, b ->
                val ok = b.unlocked
                var go by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) { go = true }
                val sc by animateFloatAsState(
                    if (go) 1f else 0f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessLow), label = "bd${r * 2 + c}"
                )
                AppCard(Modifier.weight(1f).graphicsLayer { scaleX = sc; scaleY = sc }) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier.size(54.dp).clip(CircleShape)
                                .background(if (ok) cs.primary.copy(alpha = 0.2f) else cs.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            AppIcon(badgeIcon(b.icon), size = 28.dp, tint = if (ok) cs.primary else cs.onSurfaceVariant.copy(alpha = 0.6f))
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(b.title, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
                        Text(
                            if (ok) "Unlocked" else "${b.value.coerceAtMost(b.target)} / ${b.target} ${b.unit}",
                            fontSize = 11.sp, color = cs.onSurfaceVariant
                        )
                        if (!ok) {
                            Spacer(Modifier.height(6.dp))
                            AppProgressBar(b.value.toFloat() / b.target)
                        }
                    }
                }
            }
            if (pair.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}
