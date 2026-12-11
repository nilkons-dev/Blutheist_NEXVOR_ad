package com.ankan.nofaptracker.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ankan.nofaptracker.DAY_MS
import com.ankan.nofaptracker.GOALS
import com.ankan.nofaptracker.MILESTONES
import com.ankan.nofaptracker.TrackerState
import com.ankan.nofaptracker.dailyQuote
import com.ankan.nofaptracker.greeting
import com.ankan.nofaptracker.rankFor
import com.ankan.nofaptracker.timeParts

@Composable
fun HomeScreen(
    state: TrackerState,
    now: Long,
    tasksDone: Int,
    tasksTotal: Int,
    onStart: () -> Unit,
    onReset: (String) -> Unit,
    onUrge: () -> Unit,
    onGoal: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    var showReset by remember { mutableStateOf(false) }
    var showPanic by remember { mutableStateOf(false) }
    val start = state.startMs
    val elapsed = if (start != null) now - start else 0L
    val days = elapsed / DAY_MS
    val t = timeParts(elapsed)
    val progress = (elapsed.toFloat() / (state.goalDays * DAY_MS)).coerceIn(0f, 1f)
    val animated by animateFloatAsState(progress, tween(900), label = "ring")
    val next = MILESTONES.firstOrNull { it > days }
    val best = maxOf(state.bestMs, elapsed) / DAY_MS

    Column(
        modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text(greeting(), fontSize = 14.sp, color = cs.onSurfaceVariant)
                Text("Stay Strong", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
            }
            Box(
                Modifier.clip(RoundedCornerShape(50)).background(Amber.copy(alpha = 0.14f))
                    .border(1.dp, Amber.copy(alpha = 0.5f), RoundedCornerShape(50))
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) { Text(rankFor(days), color = Amber, fontWeight = FontWeight.Bold, fontSize = 13.sp) }
        }

        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF1C2B4D), Color(0xFF111A30))))
                .border(1.dp, Color(0xFF2A3A63), RoundedCornerShape(28.dp))
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            if (start == null) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Ready to begin?", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text("Your streak starts the moment you tap.", color = cs.onSurfaceVariant, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(20.dp))
                    Button(onClick = onStart, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp)) {
                        Text("Start My Journey", fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(230.dp), contentAlignment = Alignment.Center) {
                        val track = Color(0xFF26335A)
                        val g = Brush.linearGradient(listOf(Color(0xFF4ADE80), Color(0xFF16A34A)))
                        Canvas(Modifier.fillMaxSize().padding(14.dp)) {
                            val stroke = Stroke(width = 30f, cap = StrokeCap.Round)
                            drawArc(track, 0f, 360f, false, style = stroke)
                            drawArc(g, -90f, 360f * animated, false, style = stroke)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${t.d}", fontSize = 64.sp, fontWeight = FontWeight.ExtraBold)
                            Text(if (t.d == 1L) "day clean" else "days clean", color = cs.onSurfaceVariant)
                            Spacer(Modifier.height(4.dp))
                            Text("%02d:%02d:%02d".format(t.h, t.m, t.s), fontSize = 17.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text("Goal ${state.goalDays} days  •  ${(progress * 100).toInt()}%", color = cs.onSurfaceVariant)
                    if (next != null) {
                        Spacer(Modifier.height(4.dp))
                        Text("Next milestone: $next days (${next - days} to go)", color = cs.primary, fontSize = 13.sp)
                    }
                }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile("${state.urges}", "Urges beaten", Modifier.weight(1f))
            StatTile("$tasksDone/$tasksTotal", "Tasks today", Modifier.weight(1f))
            StatTile("$best", "Best streak", Modifier.weight(1f))
        }

        Button(
            onClick = onUrge,
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(16.dp)
        ) { Text("I resisted an urge  +1", fontWeight = FontWeight.Bold) }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = { showPanic = true },
                modifier = Modifier.weight(1f).height(50.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = cs.surfaceVariant, contentColor = cs.onSurface)
            ) { Text("Urge Help") }
            if (start != null) {
                OutlinedButton(
                    onClick = { showReset = true },
                    modifier = Modifier.weight(1f).height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = cs.error)
                ) { Text("Reset") }
            }
        }

        if (state.why.isNotBlank()) {
            AppCard {
                Label("MY WHY")
                Spacer(Modifier.height(6.dp))
                Text(state.why, lineHeight = 22.sp)
            }
        }

        AppCard {
            Label("DAILY MOTIVATION")
            Spacer(Modifier.height(6.dp))
            Text(dailyQuote(), fontStyle = FontStyle.Italic, lineHeight = 22.sp)
        }

        AppCard {
            Label("GOAL (DAYS)")
            Spacer(Modifier.height(10.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GOALS.forEach { g ->
                    if (g == state.goalDays) {
                        Button(onClick = { onGoal(g) }, shape = RoundedCornerShape(14.dp)) { Text("$g") }
                    } else {
                        OutlinedButton(onClick = { onGoal(g) }, shape = RoundedCornerShape(14.dp)) { Text("$g") }
                    }
                }
            }
        }
    }

    if (showPanic) PanicDialog { showPanic = false }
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
            Text(value, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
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
                Text("Setbacks happen. Starting again is what counts.")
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
