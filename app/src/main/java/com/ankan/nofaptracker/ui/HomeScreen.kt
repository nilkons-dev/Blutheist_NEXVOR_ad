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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ankan.nofaptracker.DAY_MS
import com.ankan.nofaptracker.GOALS
import com.ankan.nofaptracker.MILESTONES
import com.ankan.nofaptracker.MOODS
import com.ankan.nofaptracker.TrackerState
import com.ankan.nofaptracker.dailyQuote
import com.ankan.nofaptracker.dayKey
import com.ankan.nofaptracker.greeting
import com.ankan.nofaptracker.nextRank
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
    isDark: Boolean,
    onStart: () -> Unit,
    onReset: (String) -> Unit,
    onQuickUrge: () -> Unit,
    onLogUrge: (Int, Int, Int) -> Unit,
    onGoal: (Int) -> Unit,
    onCheckIn: (Int) -> Unit,
    onPanicUsed: () -> Unit,
    onToggleTheme: () -> Unit,
    onCelebrate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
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
            Column {
                Text(greeting(), fontSize = 14.sp, color = cs.onSurfaceVariant)
                Text("Stay Strong", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                val gold = LocalSage.current.gold
                Box(
                    Modifier.clip(RoundedCornerShape(50)).background(gold.copy(alpha = 0.14f))
                        .border(1.dp, gold.copy(alpha = 0.5f), RoundedCornerShape(50))
                        .padding(horizontal = 13.dp, vertical = 7.dp)
                ) { Text(rankFor(days), color = gold, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                Box(
                    Modifier.size(38.dp).clip(CircleShape).background(cs.surface)
                        .border(1.dp, cs.surfaceVariant, CircleShape)
                        .pressClick(onToggleTheme),
                    contentAlignment = Alignment.Center
                ) { AppIcon(if (isDark) IconLightMode else IconDarkMode, size = 20.dp, tint = cs.onSurface) }
            }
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
                    PButton("Start My Journey", onStart, Modifier.fillMaxWidth())
                }
            }
        } else {
            Column(Modifier.enter(1)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                    Column(Modifier.weight(1f)) {
                        Text("Clean for", color = cs.onSurfaceVariant, fontWeight = FontWeight.Bold)
                        Text(
                            "${rememberCount(days.toInt())}",
                            fontSize = 104.sp, fontWeight = FontWeight.ExtraBold, color = cs.primary,
                            letterSpacing = (-4).sp, lineHeight = 104.sp
                        )
                    }
                    GrowingTree(days.toInt(), Modifier.size(150.dp))
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "${if (days == 1L) "day" else "days"} · %02d:%02d:%02d".format(t.h, t.m, t.s),
                    fontSize = 20.sp, fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(12.dp))
                GoalStrip(progress)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Goal ${state.goalDays} days · ${(progress * 100).toInt()}% · ${rankFor(days)}",
                    color = cs.onSurfaceVariant, fontSize = 13.sp
                )
            }
        }

        // Week
        AppCard(Modifier.enter(2)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Caps("This week")
                Caps("${minOf(7L, days + 1)}/7 clean", color = cs.primary)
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
        Row(Modifier.fillMaxWidth().enter(3), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("${rememberCount(state.urges)}", "Urges beaten", Modifier.weight(1f))
            StatTile("$tasksDone/$tasksTotal", "Tasks today", Modifier.weight(1f))
            StatTile("${rememberCount(best.toInt())}", "Best streak", Modifier.weight(1f))
        }

        // Next milestone
        if (start != null) {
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
        AppCard(Modifier.enter(5)) {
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
        Box(Modifier.enter(6)) { PButton("I resisted an urge  +1", { showUrge = true }, Modifier.fillMaxWidth()) }
        Row(Modifier.fillMaxWidth().enter(7), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PButton("Urge Help (SOS)", { panicTab = 0 }, Modifier.weight(1f), BtnKind.Secondary)
            if (start != null) PButton("Reset", { showReset = true }, Modifier.weight(1f), BtnKind.Danger)
        }

        // Toolkit
        Column(Modifier.enter(8), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Caps("Urge toolkit")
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

        if (state.why.isNotBlank()) {
            AppCard(Modifier.enter(9)) {
                Caps("My why")
                Spacer(Modifier.height(6.dp))
                Text(state.why, lineHeight = 22.sp)
            }
        }
        AppCard(Modifier.enter(10)) {
            Caps("Daily motivation")
            Spacer(Modifier.height(6.dp))
            Text(dailyQuote(), fontStyle = FontStyle.Italic, lineHeight = 22.sp)
        }
        AppCard(Modifier.enter(11)) {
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
            onQuick = { showUrge = false; onQuickUrge(); onCelebrate() }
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

/** A small tree that grows taller and fuller with every clean day. */
@Composable
fun GrowingTree(days: Int, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val coral = LocalSage.current.coral
    val grow = remember { Animatable(0f) }
    LaunchedEffect(Unit) { grow.animateTo(1f, tween(1500, easing = FastOutSlowInEasing)) }
    val sway by rememberInfiniteTransition(label = "sway").animateFloat(
        -2f, 2f, infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "s"
    )
    val ground = cs.surfaceVariant
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val d = days.coerceAtMost(40)
        val g = grow.value
        val trunkH = (0.2f + d * 0.016f).coerceAtMost(0.62f) * h * g
        val crown = (0.12f + d * 0.011f).coerceAtMost(0.34f) * w * g
        val baseY = h * 0.93f
        val cx = w / 2f
        drawOval(ground, Offset(cx - w * 0.3f, baseY - 6f), Size(w * 0.6f, 12f))
        rotate(sway, Offset(cx, baseY)) {
            drawLine(
                Color(0xFF7A5A3C), Offset(cx, baseY), Offset(cx, baseY - trunkH),
                strokeWidth = (4f + d * 0.35f).coerceAtMost(14f), cap = StrokeCap.Round
            )
            val n = (4 + d * 3).coerceAtMost(46)
            val crownY = baseY - trunkH
            for (i in 0 until n) {
                val a = i * 2.39996f
                val r = crown * sqrt((i + 0.5f) / n)
                val col = if (i % 3 == 0) coral else cs.primary
                drawCircle(
                    col.copy(alpha = 0.55f + 0.45f * ((i * 7) % 10) / 10f),
                    radius = (w * 0.045f + crown / 9f) * g,
                    center = Offset(cx + r * cos(a), crownY + r * sin(a) * 0.85f)
                )
            }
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
