package com.ankan.nofaptracker.ui

import android.app.TimePickerDialog
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ankan.nofaptracker.ALARM_TONES
import com.ankan.nofaptracker.Sfx
import com.ankan.nofaptracker.Task
import com.ankan.nofaptracker.clockText

/** Round tick that fills with a bounce when the task is done. */
@Composable
fun TaskTick(done: Boolean, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val fill by animateColorAsState(if (done) cs.primary else Color.Transparent, tween(250), label = "tickFill")
    val edge by animateColorAsState(if (done) cs.primary else cs.onSurfaceVariant, tween(250), label = "tickEdge")
    val pop by animateFloatAsState(
        if (done) 1f else 0.9f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessMedium), label = "tickPop"
    )
    Box(
        modifier.graphicsLayer { scaleX = pop; scaleY = pop }.size(26.dp).clip(CircleShape)
            .background(fill).border(2.dp, edge, CircleShape),
        contentAlignment = Alignment.Center
    ) { if (done) AppIcon(Icons.Filled.Check, size = 17.dp, tint = cs.onPrimary) }
}

/** Small rounded square holding the task's own icon. */
@Composable
fun TaskIconBadge(index: Int, done: Boolean, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val tint = if (done) cs.onSurfaceVariant else cs.primary
    Box(
        modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(tint.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center
    ) { AppIcon(taskIcon(index), size = 20.dp, tint = tint) }
}

/** The 25 icons, grouped by category. */
@Composable
fun IconPicker(selected: Int, onSelect: (Int) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val groups = TASK_ICONS.withIndex().groupBy { it.value.group }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        groups.forEach { (name, items) ->
            Caps(name)
            items.chunked(6).forEach { rowItems ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowItems.forEach { (i, ti) ->
                        val sel = i == selected
                        val bg by animateColorAsState(
                            if (sel) cs.primary else cs.surface, tween(200), label = "pickBg"
                        )
                        Box(
                            Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(12.dp)).background(bg)
                                .border(1.dp, if (sel) Color.Transparent else cs.surfaceVariant, RoundedCornerShape(12.dp))
                                .pressClick { onSelect(i) },
                            contentAlignment = Alignment.Center
                        ) { AppIcon(ti.icon, size = 22.dp, tint = if (sel) cs.onPrimary else cs.onSurfaceVariant) }
                    }
                    repeat(6 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/** Optional reminder time for a task. [minute] is -1 when there is no reminder. */
@Composable
fun ReminderPicker(minute: Int, onChange: (Int) -> Unit) {
    val context = LocalContext.current
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Task time", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        SageChip(if (minute < 0) "Set time" else clockText(minute), minute >= 0, {
            val start = if (minute < 0) 9 * 60 else minute
            TimePickerDialog(context, { _, h, m -> onChange(h * 60 + m) }, start / 60, start % 60, false).show()
        })
        if (minute >= 0) SageChip("Clear", false, { onChange(-1) })
    }
}

/** Daily alarm for a task: a time and one of the 30 tones. */
@Composable
fun AlarmPicker(minute: Int, tone: Int, onChange: (Int, Int) -> Unit) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    var showTones by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Alarm", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            SageChip(if (minute < 0) "Set alarm" else clockText(minute), minute >= 0, {
                val start = if (minute < 0) 8 * 60 else minute
                TimePickerDialog(context, { _, h, m -> onChange(h * 60 + m, tone) }, start / 60, start % 60, false).show()
            })
            if (minute >= 0) SageChip("Clear", false, { onChange(-1, tone) })
        }
        if (minute >= 0) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Tone", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                SageChip(ALARM_TONES.getOrElse(tone) { ALARM_TONES[0] }.first, true, { showTones = true })
            }
            Text(
                "Rings for 1 minute at the alarm time. If you do not start the task, it rings again every 5 minutes.",
                fontSize = 12.sp, color = cs.onSurfaceVariant
            )
        }
    }
    if (showTones) {
        ToneDialog(tone, { onChange(minute, it) }, { showTones = false })
    }
}

@Composable
private fun ToneDialog(selected: Int, onSelect: (Int) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    DisposableEffect(Unit) { onDispose { Sfx.stopPreview() } }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Alarm tone") },
        text = {
            Column(Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState())) {
                ALARM_TONES.forEachIndexed { i, tone ->
                    val sel = i == selected
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .pressClick { onSelect(i); Sfx.previewTone(context, i) }
                            .padding(vertical = 10.dp, horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            Modifier.size(22.dp).clip(CircleShape)
                                .background(if (sel) cs.primary else Color.Transparent)
                                .border(2.dp, if (sel) cs.primary else cs.onSurfaceVariant, CircleShape),
                            contentAlignment = Alignment.Center
                        ) { if (sel) AppIcon(Icons.Filled.Check, size = 14.dp, tint = cs.onPrimary) }
                        Text(tone.first, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } }
    )
}

@Composable
fun TaskEditDialog(task: Task, onSave: (Int, Int, Int, Int) -> Unit, onDismiss: () -> Unit) {
    var icon by remember { mutableIntStateOf(task.icon) }
    var minute by remember { mutableIntStateOf(task.remindMin) }
    var alarm by remember { mutableIntStateOf(task.alarmMin) }
    var tone by remember { mutableIntStateOf(task.alarmTone) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(task.title, maxLines = 2) },
        text = {
            Column(
                Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ReminderPicker(minute) { minute = it }
                Text(
                    "Alerts come 15, 5 and 1 minute before. At this time you get Done, Not done and Wait buttons.",
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                AlarmPicker(alarm, tone) { a, t -> alarm = a; tone = t }
                Spacer(Modifier.height(2.dp))
                IconPicker(icon) { icon = it }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(icon, minute, alarm, tone) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
