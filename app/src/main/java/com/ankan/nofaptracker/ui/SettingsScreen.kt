package com.ankan.nofaptracker.ui

import android.Manifest
import android.app.TimePickerDialog
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ankan.nofaptracker.APP_VERSION
import com.ankan.nofaptracker.AppSettings
import com.ankan.nofaptracker.GOALS
import com.ankan.nofaptracker.Notifier
import com.ankan.nofaptracker.Sfx
import com.ankan.nofaptracker.TrackerState
import com.ankan.nofaptracker.clockText
import kotlinx.coroutines.delay

@Composable
fun SettingsScreen(
    state: TrackerState,
    isDark: Boolean,
    onWhy: (String) -> Unit,
    onTheme: (Int) -> Unit,
    onAccent: (Int) -> Unit,
    onGoal: (Int) -> Unit,
    onSetPin: (String) -> Unit,
    onSettings: ((AppSettings) -> AppSettings) -> Unit,
    onTestNotification: () -> Unit,
    onExport: () -> Unit,
    onErase: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val cfg = state.settings
    val context = LocalContext.current
    var why by remember { mutableStateOf(state.why) }
    var name by remember { mutableStateOf(cfg.name) }
    var affirmation by remember { mutableStateOf(cfg.affirmation) }
    var savedWhy by remember { mutableStateOf(false) }
    var savedProfile by remember { mutableStateOf(false) }
    var showPin by remember { mutableStateOf(false) }
    var confirmErase by remember { mutableStateOf(false) }
    var confirmDefaults by remember { mutableStateOf(false) }
    val palette = if (isDark) DARK_ACCENTS else LIGHT_ACCENTS

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    fun askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 && !Notifier.canPost(context)) {
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    fun pickTime(current: Int, onPicked: (Int) -> Unit) {
        TimePickerDialog(context, { _, h, m -> onPicked(h * 60 + m) }, current / 60, current % 60, false).show()
    }

    LaunchedEffect(savedWhy) { if (savedWhy) { delay(1800); savedWhy = false } }
    LaunchedEffect(savedProfile) { if (savedProfile) { delay(1800); savedProfile = false } }

    var idx = 1
    Column(
        modifier.verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(Modifier.enter(0)) { ScreenTitle("Settings", "Make the app yours") }

        // Profile
        Group("Profile", "Used in greetings and reminders.", idx++) {
            OutlinedTextField(
                value = name, onValueChange = { if (it.length <= 20) name = it },
                modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Your name") }
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = affirmation, onValueChange = { if (it.length <= 120) affirmation = it },
                modifier = Modifier.fillMaxWidth(), label = { Text("My own motivation line") },
                supportingText = { Text("Shown on Home and in the morning reminder.") }
            )
            Spacer(Modifier.height(10.dp))
            PButton(
                if (savedProfile) "Saved" else "Save profile",
                {
                    onSettings { it.copy(name = name.trim(), affirmation = affirmation.trim()) }
                    savedProfile = true
                },
                Modifier.fillMaxWidth()
            )
        }

        Group("My reason (My Why)", "Shown in the SOS toolkit and in the noon reminder.", idx++) {
            OutlinedTextField(
                value = why, onValueChange = { why = it },
                modifier = Modifier.fillMaxWidth().height(110.dp),
                placeholder = { Text("Why am I doing this?") }
            )
            Spacer(Modifier.height(10.dp))
            PButton(if (savedWhy) "Saved" else "Save", { onWhy(why); savedWhy = true }, Modifier.fillMaxWidth())
        }

        Group("Goal", "How many days you are aiming for.", idx++) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GOALS.forEach { g -> SageChip("$g days", g == state.goalDays, { onGoal(g) }) }
            }
        }

        // Appearance
        Group("Appearance", "System follows your phone's light or dark mode.", idx++) {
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
            Spacer(Modifier.height(16.dp))
            Text("Text size", fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            SegControl(listOf("Small", "Normal", "Large"), cfg.textScale, { v -> onSettings { it.copy(textScale = v) } })
            Spacer(Modifier.height(8.dp))
            SwitchRow("Animations", "Entrance, tree and button motion.", cfg.animations) { v -> onSettings { it.copy(animations = v) } }
            SwitchRow("Growing tree", "Show the tree on the Home screen.", cfg.showTree) { v -> onSettings { it.copy(showTree = v) } }
        }

        // Home layout
        Group("Home screen", "The streak, urge button and SOS always stay. Choose what else you see.", idx++) {
            SwitchRow("This week", "Seven day clean overview.", cfg.homeWeek) { v -> onSettings { it.copy(homeWeek = v) } }
            SwitchRow("Quick stats", "Urges, tasks and best streak.", cfg.homeStats) { v -> onSettings { it.copy(homeStats = v) } }
            SwitchRow("Next milestone", "Progress to the next goal.", cfg.homeMilestone) { v -> onSettings { it.copy(homeMilestone = v) } }
            SwitchRow("Daily check-in", "Log your mood from Home.", cfg.homeCheckin) { v -> onSettings { it.copy(homeCheckin = v) } }
            SwitchRow("Urge toolkit", "Shortcuts to breathe, ground, move.", cfg.homeToolkit) { v -> onSettings { it.copy(homeToolkit = v) } }
            SwitchRow("My why", "Your reason, always in view.", cfg.homeWhy) { v -> onSettings { it.copy(homeWhy = v) } }
            SwitchRow("Daily motivation", "A quote or your own line.", cfg.homeQuote) { v -> onSettings { it.copy(homeQuote = v) } }
            SwitchRow("Goal picker", "Change your goal from Home.", cfg.homeGoals) { v -> onSettings { it.copy(homeGoals = v) } }
        }

        // Notifications
        Group("Notifications", "Reminders that keep you motivated toward your goal.", idx++) {
            SwitchRow("Enable notifications", "Master switch for every reminder.", cfg.notify) { v ->
                onSettings { it.copy(notify = v) }
                if (v) askNotificationPermission()
            }
            val on = cfg.notify
            Column(Modifier.graphicsLayer { alpha = if (on) 1f else 0.45f }) {
                TimeRow("Morning", "Start the day strong.", cfg.morningOn, cfg.morningMin, on,
                    { v -> onSettings { it.copy(morningOn = v) } },
                    { pickTime(cfg.morningMin) { m -> onSettings { it.copy(morningMin = m) } } })
                TimeRow("Afternoon", "A reminder with your reason.", cfg.noonOn, cfg.noonMin, on,
                    { v -> onSettings { it.copy(noonOn = v) } },
                    { pickTime(cfg.noonMin) { m -> onSettings { it.copy(noonMin = m) } } })
                TimeRow("Evening", "Stay safe through the hardest hours.", cfg.eveningOn, cfg.eveningMin, on,
                    { v -> onSettings { it.copy(eveningOn = v) } },
                    { pickTime(cfg.eveningMin) { m -> onSettings { it.copy(eveningMin = m) } } })
                SwitchRow("Milestone alerts", "Celebrate 1, 3, 7, 14, 30 days and more.", cfg.milestoneNotify, on) { v ->
                    onSettings { it.copy(milestoneNotify = v) }
                }
            }
            Spacer(Modifier.height(10.dp))
            PButton("Send a test notification", {
                askNotificationPermission()
                onTestNotification()
            }, Modifier.fillMaxWidth(), BtnKind.Secondary)
        }

        // Sound and feedback
        Group("Sound and feedback", "How the app responds when you do well.", idx++) {
            SwitchRow("Task complete sound", "Play a calm sound when you finish a task.", cfg.sound) { v ->
                onSettings { it.copy(sound = v) }
                if (v) Sfx.playComplete(context)
            }
            SwitchRow("Vibration", "Gentle haptic feedback on wins.", cfg.haptics) { v -> onSettings { it.copy(haptics = v) } }
            SwitchRow("Confetti", "Celebrate urges beaten and finished days.", cfg.confetti) { v -> onSettings { it.copy(confetti = v) } }
        }

        // Privacy
        Group("Privacy", "Your data never leaves this device.", idx++) {
            SwitchRow("App lock (PIN)", "Ask for a 4-digit PIN when opening the app.", state.pin.isNotEmpty()) { v ->
                if (v) showPin = true else onSetPin("")
            }
            SwitchRow("Lock when I leave", "Ask for the PIN again after switching apps.", cfg.lockOnLeave, state.pin.isNotEmpty()) { v ->
                onSettings { it.copy(lockOnLeave = v) }
            }
            SwitchRow("Hide in recent apps", "Block screenshots and blank the preview.", cfg.secureScreen) { v ->
                onSettings { it.copy(secureScreen = v) }
            }
        }

        // Data
        Group("Data", "Back up or clear everything.", idx++) {
            PButton("Export backup", onExport, Modifier.fillMaxWidth(), BtnKind.Secondary)
            Spacer(Modifier.height(10.dp))
            if (confirmDefaults) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PButton("Cancel", { confirmDefaults = false }, Modifier.weight(1f), BtnKind.Secondary)
                    PButton("Restore", {
                        confirmDefaults = false
                        onSettings { AppSettings() }
                        name = ""
                        affirmation = ""
                    }, Modifier.weight(1f))
                }
            } else {
                PButton("Restore default settings", { confirmDefaults = true }, Modifier.fillMaxWidth(), BtnKind.Secondary)
            }
            Spacer(Modifier.height(10.dp))
            if (confirmErase) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PButton("Keep data", { confirmErase = false }, Modifier.weight(1f), BtnKind.Secondary)
                    PButton("Erase", { confirmErase = false; onErase(); why = ""; name = ""; affirmation = "" }, Modifier.weight(1f), BtnKind.Danger)
                }
            } else {
                PButton("Erase all data", { confirmErase = true }, Modifier.fillMaxWidth(), BtnKind.Danger)
            }
        }

        Group("About", "NoFap Tracker · Version $APP_VERSION", idx++) {
            Text(
                "Built to help you stay consistent: a growing tree for every clean day, daily tasks to replace the urge, " +
                    "a journal to understand your triggers, and an SOS toolkit for hard moments.",
                fontSize = 13.sp, color = cs.onSurfaceVariant, lineHeight = 19.sp
            )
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

@Composable
private fun Group(title: String, subtitle: String, index: Int, content: @Composable ColumnScope.() -> Unit) {
    AppCard(Modifier.enter(index)) {
        Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Label(subtitle)
        Spacer(Modifier.height(10.dp))
        content()
    }
}

@Composable
private fun SwitchRow(
    title: String,
    desc: String,
    checked: Boolean,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Label(desc)
        }
        Switch(
            checked = checked, onCheckedChange = onChange, enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedTrackColor = cs.primary, checkedThumbColor = cs.onPrimary,
                uncheckedTrackColor = cs.surfaceVariant, uncheckedThumbColor = cs.surface,
                uncheckedBorderColor = cs.surfaceVariant
            )
        )
    }
}

@Composable
private fun TimeRow(
    title: String,
    desc: String,
    checked: Boolean,
    minute: Int,
    enabled: Boolean,
    onChecked: (Boolean) -> Unit,
    onPickTime: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Label(desc)
        }
        Text(
            clockText(minute), fontSize = 13.sp, fontWeight = FontWeight.Bold,
            color = if (checked && enabled) cs.primary else cs.onSurfaceVariant,
            modifier = Modifier.padding(end = 10.dp).clip(RoundedCornerShape(50))
                .border(1.dp, cs.surfaceVariant, RoundedCornerShape(50))
                .then(if (enabled) Modifier.pressClick(onPickTime) else Modifier)
                .padding(horizontal = 12.dp, vertical = 7.dp)
        )
        Switch(
            checked = checked, onCheckedChange = onChecked, enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedTrackColor = cs.primary, checkedThumbColor = cs.onPrimary,
                uncheckedTrackColor = cs.surfaceVariant, uncheckedThumbColor = cs.surface,
                uncheckedBorderColor = cs.surfaceVariant
            )
        )
    }
}
