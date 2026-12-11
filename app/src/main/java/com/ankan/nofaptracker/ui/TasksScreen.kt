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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import com.ankan.nofaptracker.Task
import com.ankan.nofaptracker.TrackerState
import com.ankan.nofaptracker.dayKey
import com.ankan.nofaptracker.taskStreak
import kotlinx.coroutines.delay

@Composable
fun TasksScreen(
    state: TrackerState,
    now: Long,
    onToggle: (Long) -> Unit,
    onAdd: (String, String) -> Unit,
    onDelete: (Long) -> Unit,
    onCelebrate: () -> Unit,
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

    Column(
        modifier.verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(Modifier.enter(0)) { ScreenTitle("Daily Tasks", "Replace the urge with good habits") }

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
                    Spacer(Modifier.height(4.dp))
                    Text("Best habit streak: $bestStreak ${if (bestStreak == 1) "day" else "days"}",
                        fontSize = 12.5.sp, color = cs.primary, fontWeight = FontWeight.Bold)
                }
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
                    if (!isDone && done + 1 == total) onCelebrate()
                    onToggle(t.id)
                },
                onDelete = { onDelete(t.id) },
                modifier = Modifier.enter(i + 2)
            )
        }

        AppCard(Modifier.enter(state.tasks.size + 2)) {
            Caps("New task")
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = text, onValueChange = { if (it.length <= 60) text = it },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                placeholder = { Text("e.g. Meditate for 10 minutes") }
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CATEGORIES.forEach { c -> SageChip(c, cat == c, { cat = c }) }
            }
            Spacer(Modifier.height(12.dp))
            PButton(
                "Add task",
                { if (text.isNotBlank()) { onAdd(text, cat); text = "" } },
                Modifier.fillMaxWidth(), enabled = text.isNotBlank()
            )
        }
    }
}

@Composable
private fun TaskRow(
    task: Task,
    done: Boolean,
    streak: Int,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val fill by animateColorAsState(if (done) cs.primary else Color.Transparent, tween(250), label = "fill")
    val edge by animateColorAsState(if (done) cs.primary else cs.onSurfaceVariant, tween(250), label = "edge")
    var pop by remember { mutableFloatStateOf(1f) }
    val scale by animateFloatAsState(pop, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessMedium), label = "pop")
    LaunchedEffect(done) {
        if (done) {
            pop = 0.7f
            delay(40)
            pop = 1f
        }
    }
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier.fillMaxWidth().clip(shape).background(cs.surface)
            .border(1.dp, cs.surfaceVariant, shape)
            .pressClick(onClick).padding(start = 14.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            Modifier.graphicsLayer { scaleX = scale; scaleY = scale }.size(26.dp).clip(CircleShape)
                .background(fill).border(2.dp, edge, CircleShape),
            contentAlignment = Alignment.Center
        ) { if (done) AppIcon(Icons.Filled.Check, size = 17.dp, tint = cs.onPrimary) }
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
            }
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Filled.Delete, contentDescription = "Delete task", tint = cs.onSurfaceVariant)
        }
    }
}
