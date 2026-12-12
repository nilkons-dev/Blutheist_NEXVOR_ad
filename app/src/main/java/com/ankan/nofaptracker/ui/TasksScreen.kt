package com.ankan.nofaptracker.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ankan.nofaptracker.CATEGORIES
import com.ankan.nofaptracker.DAY_MS
import com.ankan.nofaptracker.SUGGESTIONS
import com.ankan.nofaptracker.XP_PERFECT_DAY
import com.ankan.nofaptracker.XP_TASK
import com.ankan.nofaptracker.longDate
import com.ankan.nofaptracker.weekdayLetter
import com.ankan.nofaptracker.Task
import com.ankan.nofaptracker.TrackerState
import com.ankan.nofaptracker.clockText
import com.ankan.nofaptracker.dayKey
import com.ankan.nofaptracker.taskStreak
import kotlinx.coroutines.delay

@Composable
fun TasksScreen(
    state: TrackerState,
    now: Long,
    onToggle: (Long) -> Unit,
    onAdd: (String, String, Int, Int, Int, Int) -> Unit,
    onUpdate: (Long, Int, Int, Int, Int) -> Unit,
    onDelete: (Long) -> Unit,
    onCelebrate: () -> Unit,
    onCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val doneIds = state.completions[dayKey(now)] ?: emptySet()
    val total = state.tasks.size
    val done = state.tasks.count { it.id in doneIds }
    val frac by animateFloatAsState(
        if (total == 0) 0f else done.toFloat() / total, tween(800), label = "ring"
    )
    val bestStreak = state.tasks.maxOfOrNull { taskStreak(state, it.id, now) } ?: 0
    var text by remember { mutableStateOf("") }
    var cat by remember { mutableStateOf(CATEGORIES.first()) }
    var newIcon by remember { mutableIntStateOf(0) }
    var newRemind by remember { mutableIntStateOf(-1) }
    var newAlarm by remember { mutableIntStateOf(-1) }
    var newTone by remember { mutableIntStateOf(0) }
    var editing by remember { mutableStateOf<Task?>(null) }

    Column(
        modifier.verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(Modifier.enter(0)) { ScreenTitle("Daily Tasks", longDate(now)) }

        AppCard(Modifier.enter(1)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                val track = cs.surfaceVariant
                val arc = cs.primary
                Canvas(Modifier.size(86.dp)) {
                    val sw = 9.dp.toPx()
                    val inset = sw / 2f
                    val s = Size(size.width - sw, size.height - sw)
                    drawArc(track, 0f, 360f, false, Offset(inset, inset), s, style = Stroke(sw))
                    drawArc(arc, -90f, 360f * frac, false, Offset(inset, inset), s, style = Stroke(sw, cap = StrokeCap.Round))
                }
                Column {
                    Text("$done / $total", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                    Text(
                        if (total > 0 && done == total) "All done. Great discipline today!" else "tasks done today",
                        fontSize = 13.sp, color = cs.onSurfaceVariant
                    )
                    Text("Each task +$XP_TASK XP · all done +$XP_PERFECT_DAY XP bonus", fontSize = 11.5.sp, color = cs.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    Text("Best habit streak: $bestStreak ${if (bestStreak == 1) "day" else "days"}",
                        fontSize = 12.5.sp, color = cs.primary, fontWeight = FontWeight.Bold)
                }
            }
        }

        AppCard(Modifier.enter(2)) {
            val week = (6 downTo 0).map { o ->
                val ms = now - o * DAY_MS
                val ids = state.completions[dayKey(ms)] ?: emptySet()
                val c = state.tasks.count { it.id in ids }
                Triple(weekdayLetter(ms), if (total == 0) 0f else c.toFloat() / total, o == 0)
            }
            val avg = if (week.isEmpty()) 0 else (week.map { it.second }.average() * 100).toInt()
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Caps("Last 7 days")
                Caps("$avg% average", color = cs.primary)
            }
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.fillMaxWidth().height(78.dp),
                horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Bottom
            ) {
                week.forEach { (letter, ratio, today) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier.width(22.dp).height(54.dp).clip(RoundedCornerShape(6.dp)).background(cs.surfaceVariant),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                Modifier.width(22.dp).height((54f * ratio).dp)
                                    .clip(RoundedCornerShape(6.dp)).background(cs.primary)
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            letter, fontSize = 11.sp,
                            fontWeight = if (today) FontWeight.ExtraBold else FontWeight.Normal,
                            color = if (today) cs.primary else cs.onSurfaceVariant
                        )
                    }
                }
            }
            val cats = CATEGORIES.mapNotNull { c ->
                val list = state.tasks.filter { it.category == c }
                if (list.isEmpty()) null else "$c ${list.count { it.id in doneIds }}/${list.size}"
            }
            if (cats.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(cats.joinToString("   "), fontSize = 12.sp, color = cs.onSurfaceVariant)
            }
        }

        if (state.tasks.isEmpty()) {
            Text(
                "No tasks yet. Add your first one below.",
                color = cs.onSurfaceVariant, modifier = Modifier.padding(vertical = 18.dp).fillMaxWidth()
            )
        }
        state.tasks.forEachIndexed { i, t ->
            val isDone = t.id in doneIds
            TaskRow(
                task = t, done = isDone, streak = taskStreak(state, t.id, now),
                onClick = {
                    if (!isDone) {
                        onCompleted()
                        if (done + 1 == total) onCelebrate()
                    }
                    onToggle(t.id)
                },
                onDelete = { onDelete(t.id) },
                onEdit = { editing = t },
                modifier = Modifier.enter(i + 3)
            )
        }

        AppCard(Modifier.enter(state.tasks.size + 3)) {
            Caps("New task")
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = text, onValueChange = { if (it.length <= 60) text = it },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                placeholder = { Text("e.g. Meditate for 10 minutes") }
            )
            val titles = state.tasks.map { it.title.lowercase() }
            val ideas = SUGGESTIONS.filter { it.first.lowercase() !in titles }.take(5)
            if (ideas.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text("Ideas", fontSize = 12.sp, color = cs.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ideas.forEach { (title, c) -> SageChip(title, text == title, { text = title; cat = c }) }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CATEGORIES.forEach { c -> SageChip(c, cat == c, { cat = c }) }
            }
            Spacer(Modifier.height(14.dp))
            Text("Icon", fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            IconPicker(newIcon) { newIcon = it }
            Spacer(Modifier.height(14.dp))
            ReminderPicker(newRemind) { newRemind = it }
            Text(
                "Alerts come 15, 5 and 1 minute before, then Done, Not done and Wait buttons at this time.",
                fontSize = 12.sp, color = cs.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            AlarmPicker(newAlarm, newTone) { a, t -> newAlarm = a; newTone = t }
            Spacer(Modifier.height(14.dp))
            PButton(
                "Add task",
                {
                    if (text.isNotBlank()) {
                        onAdd(text, cat, newIcon, newRemind, newAlarm, newTone)
                        text = ""
                        newRemind = -1
                        newAlarm = -1
                    }
                },
                Modifier.fillMaxWidth(), enabled = text.isNotBlank()
            )
        }
    }

    editing?.let { t ->
        TaskEditDialog(
            task = t,
            onSave = { icon, minute, alarm, tone -> onUpdate(t.id, icon, minute, alarm, tone); editing = null },
            onDismiss = { editing = null }
        )
    }
}

@Composable
private fun TaskRow(
    task: Task,
    done: Boolean,
    streak: Int,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier.fillMaxWidth().clip(shape).background(cs.surface)
            .border(1.dp, cs.surfaceVariant, shape)
            .pressClick(onClick).padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        TaskTick(done)
        TaskIconBadge(task.icon, done)
        Column(Modifier.weight(1f)) {
            Text(
                task.title,
                color = if (done) cs.onSurfaceVariant else cs.onSurface,
                textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(task.category, fontSize = 11.sp, color = cs.onSurfaceVariant)
                Text(
                    "$streak day streak", fontSize = 11.sp, fontWeight = FontWeight.Bold,
                    color = if (streak > 0) cs.primary else cs.onSurfaceVariant
                )
                if (task.remindMin >= 0) {
                    Text(clockText(task.remindMin), fontSize = 11.sp, color = cs.onSurfaceVariant)
                }
                if (task.alarmMin >= 0) {
                    Text("Alarm " + clockText(task.alarmMin), fontSize = 11.sp, color = cs.onSurfaceVariant)
                }
            }
        }
        IconButton(onClick = onEdit) {
            Icon(Icons.Filled.Edit, contentDescription = "Edit task", tint = cs.onSurfaceVariant)
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Filled.Delete, contentDescription = "Delete task", tint = cs.onSurfaceVariant)
        }
    }
}
