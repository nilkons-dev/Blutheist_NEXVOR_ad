package com.ankan.nofaptracker.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ankan.nofaptracker.APP_VERSION
import com.ankan.nofaptracker.TrackerState

@Composable
fun SettingsScreen(
    state: TrackerState,
    onSaveWhy: (String) -> Unit,
    onErase: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    var why by remember(state.why) { mutableStateOf(state.why) }
    var confirm by remember { mutableStateOf(false) }

    Column(
        modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ScreenTitle("Settings", "Make the app yours")

        AppCard {
            Text("My reason (My Why)", fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Label("Shown on your home screen to keep you motivated.")
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = why,
                onValueChange = { why = it },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                label = { Text("Why am I doing this?") }
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { onSaveWhy(why) },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(14.dp)
            ) { Text("Save") }
        }

        AppCard {
            Text("Data & privacy", fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Label("Everything is stored only on this device. Nothing is uploaded.")
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = { confirm = true },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = cs.error)
            ) { Text("Erase all data") }
        }

        AppCard {
            Text("About", fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Label("NoFap Tracker  •  Version $APP_VERSION")
        }
    }

    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Erase everything?") },
            text = { Text("Your streak, tasks, journal and history will be permanently deleted.") },
            confirmButton = {
                TextButton(onClick = { confirm = false; onErase() }) { Text("Erase", color = cs.error) }
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } }
        )
    }
}
