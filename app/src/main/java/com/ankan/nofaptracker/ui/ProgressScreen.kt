package com.ankan.nofaptracker.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ankan.nofaptracker.DAY_MS
import com.ankan.nofaptracker.MILESTONES
import com.ankan.nofaptracker.TrackerState
import com.ankan.nofaptracker.formatDate

@Composable
fun ProgressScreen(state: TrackerState, now: Long, modifier: Modifier = Modifier) {
    val current = state.startMs?.let { now - it } ?: 0L
    val best = maxOf(state.bestMs, current)
    val total = state.history.sumOf { it.endMs - it.startMs } + current
    val currentDays = current / DAY_MS

    LazyColumn(modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Progress", fontSize = 26.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 20.dp)) }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("${best / DAY_MS}", "Best streak (days)", Modifier.weight(1f))
                StatCard("${state.history.size}", "Resets", Modifier.weight(1f))
                StatCard("${total / DAY_MS}", "Total clean days", Modifier.weight(1f))
            }
        }
        item { SectionTitle("Milestones") }
        items(MILESTONES) { m ->
            val done = currentDays >= m
            AppCard {
                Row(Modifier.padding(16.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(if (m == 1) "1 day" else "$m days")
                    Text(
                        if (done) "Achieved" else "Locked",
                        color = if (done) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        item { SectionTitle("History") }
        if (state.history.isEmpty()) {
            item { Text("No resets yet. Keep going!", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(state.history.reversed()) { r ->
                AppCard {
                    Column(Modifier.padding(16.dp)) {
                        Text("${(r.endMs - r.startMs) / DAY_MS}-day streak ended")
                        Text(
                            formatDate(r.endMs) + if (r.reason.isNotBlank()) "  •  ${r.reason}" else "",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
        item { androidx.compose.foundation.layout.Spacer(Modifier.padding(8.dp)) }
    }
}

@Composable
private fun StatCard(value: String, label: String, modifier: Modifier) {
    Column(modifier) {
        AppCard {
            Column(Modifier.padding(12.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(value, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
}
