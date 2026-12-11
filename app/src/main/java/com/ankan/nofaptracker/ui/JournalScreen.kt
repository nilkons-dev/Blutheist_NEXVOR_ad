package com.ankan.nofaptracker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape
import com.ankan.nofaptracker.JournalEntry
import com.ankan.nofaptracker.MOODS
import com.ankan.nofaptracker.TrackerState
import com.ankan.nofaptracker.formatDate

@Composable
fun JournalScreen(
    state: TrackerState,
    onSave: (Int, String) -> Unit,
    onDelete: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    var mood by remember { mutableIntStateOf(3) }
    var note by remember { mutableStateOf("") }

    LazyColumn(
        modifier,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { ScreenTitle("Journal", "Track your mood and reflect") }
        item {
            AppCard {
                Text("How are you feeling?", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    MOODS.forEach { (v, emoji, label) ->
                        val sel = v == mood
                        Column(
                            Modifier.clip(RoundedCornerShape(16.dp)).clickable { mood = v }.padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                Modifier.size(50.dp).clip(CircleShape)
                                    .background(if (sel) cs.primary.copy(alpha = 0.2f) else cs.surfaceVariant)
                                    .border(2.dp, if (sel) cs.primary else cs.surfaceVariant, CircleShape),
                                contentAlignment = Alignment.Center
                            ) { Text(emoji, fontSize = 24.sp) }
                            Spacer(Modifier.height(4.dp))
                            Text(label, fontSize = 11.sp, color = if (sel) cs.primary else cs.onSurfaceVariant)
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    label = { Text("Write your thoughts (optional)") }
                )
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = { onSave(mood, note); note = "" },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(16.dp)
                ) { Text("Save entry", fontWeight = FontWeight.Bold) }
            }
        }
        item { SectionTitle("Entries") }
        if (state.journal.isEmpty()) {
            item { Label("No entries yet.") }
        }
        items(state.journal, key = { it.ms }) { e -> EntryCard(e, onDelete) }
    }
}

@Composable
private fun EntryCard(e: JournalEntry, onDelete: (Long) -> Unit) {
    val emoji = MOODS.firstOrNull { it.first == e.mood }?.second ?: ""
    val label = MOODS.firstOrNull { it.first == e.mood }?.third ?: ""
    AppCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(emoji, fontSize = 26.sp)
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(label, fontWeight = FontWeight.SemiBold)
                Label(formatDate(e.ms))
            }
            IconButton(onClick = { onDelete(e.ms) }) {
                Icon(Icons.Filled.Delete, "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (e.note.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(e.note, lineHeight = 21.sp)
        }
    }
}
