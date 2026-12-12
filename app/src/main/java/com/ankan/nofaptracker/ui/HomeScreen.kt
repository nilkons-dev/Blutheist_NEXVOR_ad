package com.ankan.nofaptracker.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ankan.nofaptracker.DAY_MS
import com.ankan.nofaptracker.Quest
import com.ankan.nofaptracker.XP_TASK
import com.ankan.nofaptracker.XP_URGE
import com.ankan.nofaptracker.clockText
import com.ankan.nofaptracker.XpInfo
import com.ankan.nofaptracker.GOALS
import com.ankan.nofaptracker.MILESTONES
import com.ankan.nofaptracker.MOODS
import com.ankan.nofaptracker.TrackerState
import com.ankan.nofaptracker.dailyQuote
import com.ankan.nofaptracker.dayKey
import com.ankan.nofaptracker.greeting
import com.ankan.nofaptracker.formatDate
import com.ankan.nofaptracker.nextRank
import com.ankan.nofaptracker.wordingFor
import com.ankan.nofaptracker.nextTreeStage
import com.ankan.nofaptracker.treeStage
import com.ankan.nofaptracker.rankFor
import com.ankan.nofaptracker.timeParts
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun HomeScreen(
    state: TrackerState,
    now: Long,
    tasksDone: Int,
    tasksTotal: Int,
    xp: XpInfo,
    quests: List<Quest>,
    onTaskToggle: (Long) -> Unit,
    onStart: () -> Unit,
    onReset: (String) -> Unit,
    onQuickUrge: () -> Unit,
    onLogUrge: (Int, Int, Int) -> Unit,
    onGoal: (Int) -> Unit,
    onCheckIn: (Int) -> Unit,
    onPanicUsed: () -> Unit,
    onCelebrate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val cfg = state.settings
    val w = wordingFor(state.challengeMode)
    var showReset by remember { mutableStateOf(false) }
    var showUrge by remember { mutableStateOf(false) }
    var panicTab by remember { mutableStateOf<Int?>(null) }

    val start = state.startMs
    val elapsed = if (start != null) now - start else 0L
    val days = elapsed / DAY_MS
    val t = timeParts(elapsed)
    val progress = (elapsed.toFloat() / (state.goalDays * DAY_MS)).coerceIn(0f, 1f)
    val next = MILESTONES.firstOrNull { it > days }
    val best = maxOf(state.bestMs, elapsed) / DAY_MS
    val checkedToday = state.checkinDay == dayKey(now) && state.checkinMood > 0

    Column(
        modifier.verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        Row(
            Modifier.fillMaxWidth().enter(0),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(greeting(), fontSize = 14.sp, color = cs.onSurfaceVariant)
                Text(
                    cfg.name.trim().ifEmpty { "Stay Strong" },
                    fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1
                )
            }
            val gold = LocalSage.current.gold
            Box(
                Modifier.clip(RoundedCornerShape(50)).background(gold.copy(alpha = 0.14f))
                    .border(1.dp, gold.copy(alpha = 0.5f), RoundedCornerShape(50))
                    .padding(horizontal = 13.dp, vertical = 7.dp)
            ) { Text("Lv ${xp.level} · ${rankFor(days)}", color = gold, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
        }

        // Hero
        if (start == null) {
            AppCard(Modifier.enter(1)) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(Modifier.height(10.dp))
                    GrowingTree(0, Modifier.size(110.dp))
                    Text("Ready to begin?", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text("Your streak starts the moment you tap.", color = cs.onSurfaceVariant, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(18.dp))
                    PButton("Start My Journey", onStart, Modifier.fillMaxWidth().pulse())
                }
            }
        } else {
            Column(Modifier.enter(1)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(w.heading, color = cs.onSurfaceVariant, fontWeight = FontWeight.Bold)
                        val big = when {
                            days < 10 -> 96.sp
                            days < 100 -> 84.sp
                            else -> 62.sp
                        }
                        Text(
                            "${rememberCount(days.toInt())}",
                            fontSize = big, fontWeight = FontWeight.ExtraBold, color = cs.primary,
                            letterSpacing = (-3).sp, lineHeight = big, maxLines = 1
                        )
                        Text(
                            "${if (days == 1L) "day" else "days"} · %02d:%02d:%02d".format(t.h, t.m, t.s),
                            fontSize = 18.sp, fontWeight = FontWeight.Bold
                        )
                    }
                    if (cfg.showTree) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            GrowingTree(days.toInt(), Modifier.size(width = 168.dp, height = 196.dp))
                            Text(treeStage(days), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = cs.primary)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                GoalStrip(progress)
                Spacer(Modifier.height(8.dp))
                val left = (state.goalDays - days).coerceAtLeast(0)
                Text(
                    "Goal ${state.goalDays} days · ${(progress * 100).toInt()}% · " +
                        (if (left == 0L) "goal reached" else "$left ${if (left == 1L) "day" else "days"} left"),
                    color = cs.onSurfaceVariant, fontSize = 13.sp
                )
                val nt = nextTreeStage(days)
                Text(
                    "${state.challengeName} · Since ${formatDate(start)}" +
                        (if (nt != null && cfg.showTree) " · ${nt.second} in ${nt.first - days} ${if (nt.first - days == 1L) "day" else "days"}" else ""),
                    color = cs.onSurfaceVariant, fontSize = 12.5.sp
                )
            }
        }

        LevelCard(xp, Modifier.enter(2))
        if (cfg.homeQuests) QuestsCard(quests, Modifier.enter(2))

        if (cfg.homeTasks) {
            val doneIds = state.completions[dayKey(now)] ?: emptySet()
            AppCard(Modifier.enter(3)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Caps("Today's tasks")
                    Caps("$tasksDone / $tasksTotal done", color = cs.primary)
                }
                Spacer(Modifier.height(6.dp))
                if (state.tasks.isEmpty()) {
                    Text("No tasks yet. Add some in the Tasks tab.", color = cs.onSurfaceVariant, fontSize = 13.sp)
                }
                state.tasks.forEach { t ->
                    val isDone = t.id in doneIds
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .pressClick { onTaskToggle(t.id) }.padding(vertical = 7.dp, horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TaskTick(isDone)
                        TaskIconBadge(t.icon, isDone)
                        Column(Modifier.weight(1f)) {
                            Text(
                                t.title, maxLines = 1,
                                color = if (isDone) cs.onSurfaceVariant else cs.onSurface,
                                textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
                            )
                            if (t.remindMin >= 0) Text(clockText(t.remindMin), fontSize = 11.sp, color = cs.onSurfaceVariant)
                        }
                        Text(
                            "+$XP_TASK XP", fontSize = 11.sp, fontWeight = FontWeight.Bold,
                            color = if (isDone) cs.primary else cs.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Week
        if (cfg.homeWeek) AppCard(Modifier.enter(2)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Caps("This week")
                Caps("${minOf(7L, days + 1)}/7 ${w.dayWord}", color = cs.primary)
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                (6 downTo 0).forEachIndexed { idx, o ->
                    val c = Calendar.getInstance()
                    c.timeInMillis = now - o * DAY_MS
                    val letter = "SMTWTFS"[c.get(Calendar.DAY_OF_WEEK) - 1].toString()
                    DayDot(start != null && o <= days, o == 0, letter, idx)
                }
            }
        }

        // Stats
        if (cfg.homeStats) Row(Modifier.fillMaxWidth().enter(3), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("${rememberCount(state.urges)}", w.winTitle, Modifier.weight(1f))
            StatTile("$tasksDone/$tasksTotal", "Tasks today", Modifier.weight(1f))
            StatTile("${rememberCount(best.toInt())}", "Best streak", Modifier.weight(1f))
        }

        // Next milestone
        if (start != null && cfg.homeMilestone) {
            AppCard(Modifier.enter(4)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Caps("Next milestone")
                    if (next != null) Text("$next ${if (next == 1) "day" else "days"}", color = cs.primary, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(10.dp))
                val prev = (listOf(0) + MILESTONES).last { it <= days }
                val frac = if (next == null) 1f else ((elapsed.toFloat() / DAY_MS) - prev) / (next - prev)
                AppProgressBar(frac)
                Spacer(Modifier.height(8.dp))
                val nr = nextRank(days)
                val info = if (next == null) "You passed every milestone."
                else "${next - days} ${if (next - days == 1L) "day" else "days"} to go" +
                    (if (nr != null) ". Next rank: ${nr.second} at ${nr.first} days" else "") + "."
                Text(info, fontSize = 12.5.sp, color = cs.onSurfaceVariant)
            }
        }

        // Check-in
        if (cfg.homeCheckin) AppCard(Modifier.enter(5)) {
            Caps("Daily check-in")
            Spacer(Modifier.height(8.dp))
            if (checkedToday) {
                val m = MOODS.first { it.value == state.checkinMood }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AppIcon(moodIcon(m.value), size = 38.dp, tint = cs.primary)
                    Column {
                        Text("Checked in. Nice.", fontWeight = FontWeight.Bold)
                        Text("Feeling ${m.label.lowercase()} today", fontSize = 12.5.sp, color = cs.onSurfaceVariant)
                    }
                }
            } else {
                Text("How are you feeling right now?", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MOODS.forEach { m ->
                        Column(
                            Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                                .border(1.5.dp, cs.surfaceVariant, RoundedCornerShape(12.dp))
                                .pressClick { onCheckIn(m.value) }.padding(vertical = 9.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            AppIcon(moodIcon(m.value), size = 26.dp, tint = cs.onSurfaceVariant)
                            Text(m.label, fontSize = 11.sp, color = cs.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Actions
        Box(Modifier.enter(6)) { PButton("${w.winButton}  +$XP_URGE XP", { showUrge = true }, Modifier.fillMaxWidth().pulse()) }
        Row(Modifier.fillMaxWidth().enter(7), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PButton(w.sos, { panicTab = 0 }, Modifier.weight(1f), BtnKind.Secondary)
            if (start != null) PButton("Reset", { showReset = true }, Modifier.weight(1f), BtnKind.Danger)
        }

        // Toolkit
        if (cfg.homeToolkit) Column(Modifier.enter(8), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Caps("${w.sos.substringBefore(" (")} toolkit")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(IconBreathe to "Breathe", IconGround to "Ground", IconMove to "Move", IconWhy to "My why")
                    .forEachIndexed { i, (toolIcon, label) ->
                        Column(
                            Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(cs.surface)
                                .border(1.dp, cs.surfaceVariant, RoundedCornerShape(14.dp))
                                .pressClick { panicTab = i }.padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            AppIcon(toolIcon, size = 24.dp, tint = cs.primary)
                            Spacer(Modifier.height(4.dp))
                            Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                    }
            }
        }

        if (cfg.homeWhy && state.why.isNotBlank()) {
            AppCard(Modifier.enter(9)) {
                Caps("My why")
                Spacer(Modifier.height(6.dp))
                Text(state.why, lineHeight = 22.sp)
            }
        }
        if (cfg.homeQuote) AppCard(Modifier.enter(10)) {
            Caps("Daily motivation")
            Spacer(Modifier.height(6.dp))
            Text(cfg.affirmation.trim().ifEmpty { dailyQuote() }, fontStyle = FontStyle.Italic, lineHeight = 22.sp)
        }
        if (cfg.homeGoals) AppCard(Modifier.enter(11)) {
            Caps("Goal (days)")
            Spacer(Modifier.height(10.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GOALS.forEach { g -> SageChip("$g", g == state.goalDays, { onGoal(g) }) }
            }
        }
    }

    if (showUrge) {
        UrgeSheet(
            onDismiss = { showUrge = false },
            onSave = { i, tr, h -> showUrge = false; onLogUrge(i, tr, h); onCelebrate() },
            onQuick = { showUrge = false; onQuickUrge(); onCelebrate() },
            title = w.sheetTitle
        )
    }
    panicTab?.let { tab ->
        PanicDialog(
            startTab = tab, why = state.why, days = days,
            onUsed = onPanicUsed, onDismiss = { panicTab = null }
        )
    }
    if (showReset) {
        ResetDialog(
            onConfirm = { reason -> showReset = false; onReset(reason) },
            onDismiss = { showReset = false }
        )
    }
}

@Composable
private fun StatTile(value: String, label: String, modifier: Modifier) {
    AppCard(modifier) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
            Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun DayDot(clean: Boolean, today: Boolean, letter: String, index: Int) {
    val cs = MaterialTheme.colorScheme
    var go by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { go = true }
    val scale by animateFloatAsState(
        if (go) 1f else 0f,
        spring(dampingRatio = 0.5f, stiffness = 200f), label = "dot"
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            Modifier.graphicsLayer { scaleX = scale; scaleY = scale }.size(30.dp).clip(CircleShape)
                .background(if (clean) cs.primary else Color.Transparent)
                .border(if (today) 2.5.dp else 2.dp, if (clean || today) cs.primary else cs.surfaceVariant, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (clean) AppIcon(Icons.Filled.Check, size = 17.dp, tint = cs.onPrimary)
        }
        Text(letter, fontSize = 11.sp, color = cs.onSurfaceVariant)
    }
}

/** 30 segments that fill in one after another, with the current one blinking. */
@Composable
private fun GoalStrip(progress: Float) {
    val cs = MaterialTheme.colorScheme
    val target = (progress * 30).toInt().coerceIn(0, 30)
    var go by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { go = true }
    val shown by animateIntAsState(if (go) target else 0, tween(1200, easing = FastOutSlowInEasing), label = "strip")
    val blink by rememberInfiniteTransition(label = "blink").animateFloat(
        1f, 0.35f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "b"
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        for (i in 0 until 30) {
            val color = when {
                i < shown -> cs.primary
                i == shown && i < 30 -> LocalSage.current.coral.copy(alpha = blink)
                else -> cs.surfaceVariant
            }
            Box(Modifier.weight(1f).height(26.dp).clip(RoundedCornerShape(3.dp)).background(color))
        }
    }
}

@Composable
private fun ResetDialog(onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var reason by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reset your streak?") },
        text = {
            Column {
                Text("Setbacks happen. Starting again is what counts. Your best streak is kept.")
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("What triggered it? (optional)") }
                )
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(reason) }) { Text("Reset") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
