package com.ankan.nofaptracker.ui

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ankan.nofaptracker.DAY_MS
import com.ankan.nofaptracker.GOALS
import com.ankan.nofaptracker.TrackerState
import com.ankan.nofaptracker.dailyQuote
import com.ankan.nofaptracker.timeParts

@Composable
fun HomeScreen(
    state: TrackerState,
    now: Long,
    onStart: () -> Unit,
    onReset: (String) -> Unit,
    onGoal: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var showReset by remember { mutableStateOf(false) }
    var showPanic by remember { mutableStateOf(false) }
    val start = state.startMs

    Column(
        modifier.verticalScroll(rememberScrollState()).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Stay Strong", fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(20.dp))

        if (start == null) {
            AppCard {
                Column(Modifier.padding(24.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Ready to begin your journey?", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = onStart, modifier = Modifier.fillMaxWidth()) { Text("Start Now") }
                }
            }
        } else {
            val elapsed = now - start
            val t = timeParts(elapsed)
            val progress = (elapsed.toFloat() / (state.goalDays * DAY_MS)).coerceIn(0f, 1f)
            ProgressRing(progress, Modifier.size(240.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${t.d}", fontSize = 64.sp, fontWeight = FontWeight.ExtraBold)
                    Text("days", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "%02d:%02d:%02d".format(t.h, t.m, t.s),
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Goal: ${state.goalDays} days  •  ${(progress * 100).toInt()}% complete",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = { showPanic = true },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
            ) { Text("Urge Help") }
            if (start != null) {
                Button(
                    onClick = { showReset = true },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onBackground
                    )
                ) { Text("Reset") }
            }
        }

        Spacer(Modifier.height(20.dp))
        AppCard {
            Column(Modifier.padding(16.dp)) {
                Text("Daily motivation", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                Spacer(Modifier.height(6.dp))
                Text(dailyQuote(), fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)
            }
        }

        Spacer(Modifier.height(16.dp))
        AppCard {
            Column(Modifier.padding(16.dp)) {
                Text("Goal (days)", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GOALS.forEach { g ->
                        if (g == state.goalDays) {
                            Button(onClick = { onGoal(g) }) { Text("$g") }
                        } else {
                            OutlinedButton(onClick = { onGoal(g) }) { Text("$g") }
                        }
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
fun AppCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) { content() }
}

@Composable
private fun ProgressRing(progress: Float, modifier: Modifier, content: @Composable () -> Unit) {
    val track = MaterialTheme.colorScheme.surfaceVariant
    val accent = MaterialTheme.colorScheme.primary
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize().padding(14.dp)) {
            val stroke = Stroke(width = 28f, cap = StrokeCap.Round)
            drawArc(track, 0f, 360f, false, style = stroke)
            drawArc(accent, -90f, 360f * progress, false, style = stroke)
        }
        content()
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
                Text("Setbacks happen. Starting again is what counts.", textAlign = TextAlign.Start)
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
