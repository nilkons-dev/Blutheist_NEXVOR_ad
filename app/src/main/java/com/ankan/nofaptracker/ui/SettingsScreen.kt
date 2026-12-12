package com.ankan.nofaptracker.ui

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.ankan.nofaptracker.CHALLENGE_PRESETS
import com.ankan.nofaptracker.GOALS
import com.ankan.nofaptracker.INTENSITY_GAPS
import com.ankan.nofaptracker.INTENSITY_NAMES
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
    onChallenge: (String, Int) -> Unit,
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
    var chName by remember { mutableStateOf(state.challengeName) }
    var chMode by remember { mutableIntStateOf(state.challengeMode) }
    var affirmation by remember { mutableStateOf(cfg.affirmation) }
    var savedWhy by remember { mutableStateOf(false) }
    var savedProfile by remember { mutableStateOf(false) }
    var page by rememberSaveable { mutableIntStateOf(-1) }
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

    val scroll = rememberScrollState()
    LaunchedEffect(page) { scroll.scrollTo(0) }
    BackHandler(enabled = page >= 0) { page = -1 }
    Column(
        modifier.verticalScroll(scroll).padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val menu = listOf(
            SettingsPage("Challenge", "What you are working on", Icons.Outlined.EmojiEvents),
            SettingsPage("Profile", "Name and your own motivation line", Icons.Outlined.Person),
            SettingsPage("Reason and goal", "Why you started and your target days", Icons.Outlined.Flag),
            SettingsPage("Appearance", "Theme, colors, text size, animations", Icons.Outlined.Palette),
            SettingsPage("Home screen", "Choose what Home shows", Icons.Outlined.Dashboard),
            SettingsPage("Notifications", "Random reminders and task alerts", Icons.Outlined.Notifications),
            SettingsPage("Sound and feedback", "Sounds, vibration, confetti", Icons.Outlined.VolumeUp),
            SettingsPage("Privacy", "PIN lock and screen hiding", Icons.Outlined.Lock),
            SettingsPage("Data", "Backup, restore defaults, erase", Icons.Outlined.Storage),
            SettingsPage("About", "Version $APP_VERSION", Icons.Outlined.Info)
        )
        AnimatedContent(
            targetState = page,
            transitionSpec = {
                if (!cfg.animations) {
                    EnterTransition.None togetherWith ExitTransition.None
                } else {
                    val dir = if (targetState > initialState) 1 else -1
                    (fadeIn(tween(260)) + slideInHorizontally(tween(300)) { full -> full / 6 * dir }) togetherWith
                        (fadeOut(tween(140)) + slideOutHorizontally(tween(300)) { full -> -full / 6 * dir })
                }
            },
            label = "settingsPage"
        ) { p ->
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                var idx = 1
                if (p < 0) {
                    Box(Modifier.enter(0)) { ScreenTitle("Settings", "Make the app yours") }
                    menu.forEachIndexed { i, item ->
                        MenuRow(item, Modifier.enter(i + 1)) { page = i }
                    }
                } else {
                    Row(
                        Modifier.fillMaxWidth().enter(0),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            Modifier.size(40.dp).clip(CircleShape).background(cs.surface)
                                .border(1.dp, cs.surfaceVariant, CircleShape).pressClick { page = -1 },
                            contentAlignment = Alignment.Center
                        ) { AppIcon(Icons.Filled.ArrowBack, size = 20.dp, tint = cs.onSurface) }
                        Text(menu[p].title, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    when (p) {
                        0 -> {
                            Group("Challenge", "Track any goal: quit a habit, build a skill, get fit.", idx++) {
                                OutlinedTextField(
                                    value = chName, onValueChange = { if (it.length <= 24) chName = it },
                                    modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Challenge name") }
                                )
                                Spacer(Modifier.height(12.dp))
                                Text("Type", fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.height(8.dp))
                                SegControl(listOf("Quit a habit", "Build a habit"), chMode, { chMode = it })
                                Spacer(Modifier.height(4.dp))
                                Label(if (chMode == 0) "Counts clean days. Win button is for beating urges." else "Counts active days. Win button is for beating excuses.")
                                Spacer(Modifier.height(12.dp))
                                Text("Quick pick", fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.height(8.dp))
                                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CHALLENGE_PRESETS.forEach { (n, m) ->
                                        SageChip(n, chName == n, { chName = n; chMode = m })
                                    }
                                }
                                Spacer(Modifier.height(14.dp))
                                PButton("Save challenge", { onChallenge(chName, chMode) }, Modifier.fillMaxWidth())
                                Spacer(Modifier.height(6.dp))
                                Label("Your streak and progress stay as they are. To begin a fresh challenge, use Reset on Home or Erase in Data.")
                            }
                        }
                        1 -> {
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
                        }
                        2 -> {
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
                        }
                        3 -> {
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
                        }
                        4 -> {
                    Group("Home screen", "The streak, level, urge button and SOS always stay. Choose what else you see.", idx++) {
                        SwitchRow("This week", "Seven day clean overview.", cfg.homeWeek) { v -> onSettings { it.copy(homeWeek = v) } }
                        SwitchRow("Quick stats", "Urges, tasks and best streak.", cfg.homeStats) { v -> onSettings { it.copy(homeStats = v) } }
                        SwitchRow("Next milestone", "Progress to the next goal.", cfg.homeMilestone) { v -> onSettings { it.copy(homeMilestone = v) } }
                        SwitchRow("Daily check-in", "Log your mood from Home.", cfg.homeCheckin) { v -> onSettings { it.copy(homeCheckin = v) } }
                        SwitchRow("Urge toolkit", "Shortcuts to breathe, ground, move.", cfg.homeToolkit) { v -> onSettings { it.copy(homeToolkit = v) } }
                        SwitchRow("My why", "Your reason, always in view.", cfg.homeWhy) { v -> onSettings { it.copy(homeWhy = v) } }
                        SwitchRow("Daily motivation", "A quote or your own line.", cfg.homeQuote) { v -> onSettings { it.copy(homeQuote = v) } }
                        SwitchRow("Today's tasks", "Tick tasks right from Home.", cfg.homeTasks) { v -> onSettings { it.copy(homeTasks = v) } }
                        SwitchRow("Daily quests", "Today's XP quests.", cfg.homeQuests) { v -> onSettings { it.copy(homeQuests = v) } }
                        SwitchRow("Goal picker", "Change your goal from Home.", cfg.homeGoals) { v -> onSettings { it.copy(homeGoals = v) } }
                    }
                        }
                        5 -> {
                    Group("Notifications", "Reminders that keep you motivated toward your goal.", idx++) {
                        SwitchRow("Enable notifications", "Master switch for every reminder.", cfg.notify) { v ->
                            onSettings { it.copy(notify = v) }
                            if (v) askNotificationPermission()
                        }
                        val on = cfg.notify
                        Column(Modifier.graphicsLayer { alpha = if (on) 1f else 0.45f }) {
                            Text("How often", fontWeight = FontWeight.SemiBold)
                            Label("Reminders come at random gaps, not on a fixed clock.")
                            Spacer(Modifier.height(8.dp))
                            SegControl(
                                INTENSITY_NAMES, cfg.intensity,
                                { i -> onSettings { it.copy(intensity = i) } }
                            )
                            val (lo, hi) = INTENSITY_GAPS[cfg.intensity.coerceIn(0, 2)]
                            Spacer(Modifier.height(6.dp))
                            Label("Next one arrives after $lo to $hi minutes, only between the times below.")
                            Spacer(Modifier.height(8.dp))
                            TimeRow("Active from", "Reminders start at this time.", true, cfg.startMin, on, {}, {
                                pickTime(cfg.startMin) { m -> onSettings { it.copy(startMin = m, endMin = maxOf(it.endMin, m)) } }
                            })
                            TimeRow("Active until", "No reminders after this time.", true, cfg.endMin, on, {}, {
                                pickTime(cfg.endMin) { m -> onSettings { it.copy(endMin = maxOf(m, it.startMin)) } }
                            })
                            Label("Reminders for a single task are set when you add or edit that task.")
                            SwitchRow("Pending task reminders", "Ask again and again until your tasks are done.", cfg.taskNudges, on) { v ->
                                onSettings { it.copy(taskNudges = v) }
                            }
                            SwitchRow("Task alarms", "Ring at the alarm time of a task, again every 5 minutes until you start it.", cfg.alarms, on) { v ->
                                onSettings { it.copy(alarms = v) }
                            }
                            SwitchRow("Keep running in background", "Stay active after the app is closed and start when the phone turns on.", cfg.keepAlive, on) { v ->
                                onSettings { it.copy(keepAlive = v) }
                            }
                            SwitchRow("Milestone alerts", "Celebrate 1, 3, 7, 14, 30 days and more.", cfg.milestoneNotify, on) { v ->
                                onSettings { it.copy(milestoneNotify = v) }
                            }
                        }
                        if (!com.ankan.nofaptracker.ReminderScheduler.canUseExact(context)) {
                            Spacer(Modifier.height(6.dp))
                            Label("Android is limiting reminder timing. Allow exact alarms so they arrive on time.")
                            Spacer(Modifier.height(8.dp))
                            PButton("Allow exact reminders", {
                                try {
                                    context.startActivity(
                                        android.content.Intent(
                                            android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                            android.net.Uri.parse("package:" + context.packageName)
                                        )
                                    )
                                } catch (e: Exception) { }
                            }, Modifier.fillMaxWidth(), BtnKind.Secondary)
                        }
                        Spacer(Modifier.height(8.dp))
                        Label("If reminders still do not show, set this app to No restrictions in battery settings.")
                        Spacer(Modifier.height(8.dp))
                        PButton("Open battery settings", {
                            try {
                                context.startActivity(android.content.Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                            } catch (e: Exception) { }
                        }, Modifier.fillMaxWidth(), BtnKind.Secondary)
                        Spacer(Modifier.height(10.dp))
                        PButton("Send a test notification", {
                            askNotificationPermission()
                            onTestNotification()
                        }, Modifier.fillMaxWidth(), BtnKind.Secondary)
                    }
                        }
                        6 -> {
                    Group("Sound and feedback", "How the app responds when you do well.", idx++) {
                        SwitchRow("Task complete sound", "Play a calm sound when you finish a task.", cfg.sound) { v ->
                            onSettings { it.copy(sound = v) }
                            if (v) Sfx.playComplete(context)
                        }
                        SwitchRow("Vibration", "Gentle haptic feedback on wins.", cfg.haptics) { v -> onSettings { it.copy(haptics = v) } }
                        SwitchRow("Confetti", "Celebrate urges beaten and finished days.", cfg.confetti) { v -> onSettings { it.copy(confetti = v) } }
                    }
                        }
                        7 -> {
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
                        }
                        8 -> {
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
                        }
                        9 -> {
                    Group("About", "Challenge Tracker · Version $APP_VERSION", idx++) {
                        Text(
                            "A challenge and habit tracker: a growing tree for every day you stay on track, daily tasks with alerts and alarms, " +
                                "XP and levels, a journal to understand yourself, and an SOS toolkit for hard moments.",
                            fontSize = 13.sp, color = cs.onSurfaceVariant, lineHeight = 19.sp
                        )
                    }
                        }
                        else -> {}
                    }
                }
            }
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
    }
}

class SettingsPage(val title: String, val subtitle: String, val icon: ImageVector)

@Composable
private fun MenuRow(item: SettingsPage, modifier: Modifier, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier.fillMaxWidth().clip(shape).background(cs.surface).border(1.dp, cs.surfaceVariant, shape)
            .pressClick(onClick).padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(cs.primary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) { AppIcon(item.icon, size = 22.dp, tint = cs.primary) }
        Column(Modifier.weight(1f)) {
            Text(item.title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Label(item.subtitle)
        }
        AppIcon(Icons.Filled.KeyboardArrowRight, size = 24.dp, tint = cs.onSurfaceVariant)
    }
}
