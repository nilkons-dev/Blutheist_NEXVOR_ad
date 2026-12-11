package com.ankan.nofaptracker.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ankan.nofaptracker.APP_VERSION
import com.ankan.nofaptracker.TrackerState
import kotlinx.coroutines.delay

@Composable
fun SettingsScreen(
    state: TrackerState,
    isDark: Boolean,
    onWhy: (String) -> Unit,
    onTheme: (Int) -> Unit,
    onAccent: (Int) -> Unit,
    onSetPin: (String) -> Unit,
    onExport: () -> Unit,
    onErase: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    var why by remember { mutableStateOf(state.why) }
    var saved by remember { mutableStateOf(false) }
    var showPin by remember { mutableStateOf(false) }
    var confirmErase by remember { mutableStateOf(false) }
    val palette = if (isDark) DARK_ACCENTS else LIGHT_ACCENTS

    LaunchedEffect(saved) {
        if (saved) {
            delay(1800)
            saved = false
        }
    }

    Column(
        modifier.verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(Modifier.enter(0)) { ScreenTitle("Settings", "Make the app yours") }

        AppCard(Modifier.enter(1)) {
            Text("My reason (My Why)", fontWeight = FontWeight.Bold)
            Label("Shown on your home screen and in the SOS toolkit.")
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = why, onValueChange = { why = it },
                modifier = Modifier.fillMaxWidth().height(120.dp),
                placeholder = { Text("Why am I doing this?") }
            )
            Spacer(Modifier.height(10.dp))
            PButton(if (saved) "Saved ✓" else "Save", { onWhy(why); saved = true }, Modifier.fillMaxWidth())
        }

        AppCard(Modifier.enter(2)) {
            Text("Appearance", fontWeight = FontWeight.Bold)
            Label("Pick a theme. System follows your phone.")
            Spacer(Modifier.height(12.dp))
            SegControl(listOf("Light", "Dark", "System"), state.themeMode, onTheme)
            Spacer(Modifier.height(16.dp))
            Text("Accent color", fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                palette.forEachIndexed { i, c ->
                    val sel = state.accent == i
                    val s by animateFloatAsState(
                        if (sel) 1.15f else 1f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium), label = "sw$i"
                    )
                    Box(
                        Modifier.graphicsLayer { scaleX = s; scaleY = s }.size(38.dp).clip(CircleShape).background(c)
                            .border(3.dp, if (sel) cs.onSurface else Color.Transparent, CircleShape)
                            .pressClick { onAccent(i) }
                    )
                }
            }
        }

        AppCard(Modifier.enter(3)) {
            Text("Privacy", fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("App lock (PIN)", fontWeight = FontWeight.SemiBold)
                    Label("Ask for a 4-digit PIN when opening the app")
                }
                Switch(
                    checked = state.pin.isNotEmpty(),
                    onCheckedChange = { if (it) showPin = true else onSetPin("") },
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = cs.primary, checkedThumbColor = cs.onPrimary,
                        uncheckedTrackColor = cs.surfaceVariant, uncheckedThumbColor = cs.surface,
                        uncheckedBorderColor = cs.surfaceVariant
                    )
                )
            }
        }

        AppCard(Modifier.enter(4)) {
            Text("Data", fontWeight = FontWeight.Bold)
            Label("Everything is stored only on this device. Nothing is uploaded.")
            Spacer(Modifier.height(12.dp))
            PButton("Export backup", onExport, Modifier.fillMaxWidth(), BtnKind.Secondary)
            Spacer(Modifier.height(10.dp))
            if (confirmErase) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PButton("Keep data", { confirmErase = false }, Modifier.weight(1f), BtnKind.Secondary)
                    PButton("Erase", { confirmErase = false; onErase(); why = "" }, Modifier.weight(1f), BtnKind.Danger)
                }
            } else {
                PButton("Erase all data", { confirmErase = true }, Modifier.fillMaxWidth(), BtnKind.Danger)
            }
        }

        AppCard(Modifier.enter(5)) {
            Text("About", fontWeight = FontWeight.Bold)
            Label("NoFap Tracker · Version $APP_VERSION")
        }
    }

    if (showPin) {
        var pin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPin = false },
            title = { Text("Set a 4-digit PIN") },
            text = {
                Column {
                    Text("You will need it every time you open the app. Do not forget it.", fontSize = 14.sp)
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { v -> if (v.length <= 4 && v.all { it.isDigit() }) pin = v },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        label = { Text("PIN") }
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = pin.length == 4,
                    onClick = { onSetPin(pin); showPin = false }
                ) { Text("Save PIN") }
            },
            dismissButton = { TextButton(onClick = { showPin = false }) { Text("Cancel") } }
        )
    }
}
