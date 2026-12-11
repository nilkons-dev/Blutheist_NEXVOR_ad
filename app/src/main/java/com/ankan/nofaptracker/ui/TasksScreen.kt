package com.ankan.nofaptracker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ankan.nofaptracker.Task
import com.ankan.nofaptracker.TrackerState

@Composable
fun TasksScreen(
    state: TrackerState,
    today: String,
    onToggle: (Long) -> Unit,
    onAdd: (String) -> Unit,
    onDelete: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val doneSet = state.completions[today] ?: emptySet()
    val total = state.tasks.size
    val done = state.tasks.count { it.id in doneSet }
    var showAdd by remember { mutableStateOf(false) }

    Box(modifier) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { ScreenTitle("Daily Tasks", "Replace the urge with good habits") }
            item {
                AppCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Today's progress", fontWeight = FontWeight.SemiBold)
                        Text("$done / $total", color = cs.primary, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(12.dp))
                    AppProgressBar(if (total == 0) 0f else done / total.toFloat())
                    if (total > 0 && done == total) {
                        Spacer(Modifier.height(10.dp))
                        Text("All done. Great discipline today!", color = cs.primary, fontSize = 13.sp)
                    }
                }
            }
            if (state.tasks.isEmpty()) {
                item { Label("No tasks yet. Tap + to add your first one.") }
            }
            items(state.tasks, key = { it.id }) { task ->
                TaskRow(task, task.id in doneSet, { onToggle(task.id) }, { onDelete(task.id) })
            }
        }
        FloatingActionButton(
            onClick = { showAdd = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
            containerColor = cs.primary,
            contentColor = cs.onPrimary
        ) { Icon(Icons.Filled.Add, contentDescription = "Add task") }
    }

    if (showAdd) {
        var text by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("New daily task") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    label = { Text("e.g. Meditate for 10 minutes") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (text.isNotBlank()) onAdd(text)
                    showAdd = false
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun TaskRow(task: Task, done: Boolean, onToggle: () -> Unit, onDelete: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(20.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(cs.surface)
            .border(1.dp, cs.surfaceVariant, shape)
            .clickable { onToggle() }
            .padding(start = 16.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(28.dp).clip(CircleShape)
                .background(if (done) cs.primary else Color.Transparent)
                .border(2.dp, if (done) cs.primary else cs.onSurfaceVariant, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (done) Icon(Icons.Filled.Check, null, tint = cs.onPrimary, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(14.dp))
        Text(
            task.title,
            modifier = Modifier.weight(1f),
            color = if (done) cs.onSurfaceVariant else cs.onSurface,
            textDecoration = if (done) TextDecoration.LineThrough else null
        )
        IconButton(onClick = onDelete) {
            Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = cs.onSurfaceVariant)
        }
    }
}
