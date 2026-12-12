package com.ankan.nofaptracker

import android.app.Activity
import android.content.Intent
import android.Manifest
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.ui.Alignment
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ankan.nofaptracker.ui.Confetti
import com.ankan.nofaptracker.ui.LevelUpDialog
import com.ankan.nofaptracker.ui.RewardBanner
import com.ankan.nofaptracker.ui.HomeScreen
import com.ankan.nofaptracker.ui.JournalScreen
import com.ankan.nofaptracker.ui.LockScreen
import com.ankan.nofaptracker.ui.NoFapTheme
import com.ankan.nofaptracker.ui.ProgressScreen
import com.ankan.nofaptracker.ui.SettingsScreen
import com.ankan.nofaptracker.ui.TasksScreen
import com.ankan.nofaptracker.ui.isDarkMode
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Notifier.ensureChannels(this)
        setContent { AppRoot() }
    }
}

@Composable
fun AppRoot(vm: TrackerViewModel = viewModel()) {
    val state by vm.state.collectAsState()
    NoFapTheme(state.themeMode, state.accent, textScaleValue(state.settings.textScale), state.settings.animations) { AppContent(vm, state) }
}

@Composable
private fun AppContent(vm: TrackerViewModel, state: TrackerState) {
    val cs = MaterialTheme.colorScheme
    val dark = isDarkMode(state.themeMode, isSystemInDarkTheme())
    val view = LocalView.current
    val context = LocalContext.current
    val cfg = state.settings
    val haptic = LocalHapticFeedback.current
    val bg = cs.background.toArgb()
    val bar = cs.surface.toArgb()
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = bg
                window.navigationBarColor = bar
                val c = WindowCompat.getInsetsController(window, view)
                c.isAppearanceLightStatusBars = !dark
                c.isAppearanceLightNavigationBars = !dark
                if (cfg.secureScreen) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
    }

    var unlocked by rememberSaveable { mutableStateOf(false) }

    // Ask for notification permission once when the app opens (Android 13+).
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (cfg.notify && Build.VERSION.SDK_INT >= 33 && !Notifier.canPost(context)) {
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    // Keep reminders in line with the settings and the streak.
    LaunchedEffect(state.settings.keepAlive, state.challengeName) {
        if (state.settings.keepAlive) KeepAliveService.start(context) else KeepAliveService.stop(context)
    }
    LaunchedEffect(state.settings, state.startMs, state.tasks) { ReminderScheduler.scheduleAll(context, state) }

    // Lock again when the user leaves the app, if they asked for it.
    val lifecycle = (view.context as? ComponentActivity)?.lifecycle
    DisposableEffect(lifecycle, cfg.lockOnLeave, state.pin) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && cfg.lockOnLeave && state.pin.isNotEmpty()) unlocked = false
        }
        lifecycle?.addObserver(observer)
        onDispose { lifecycle?.removeObserver(observer) }
    }
    if (state.pin.isNotEmpty() && !unlocked) {
        LockScreen(state.pin) { unlocked = true }
        return
    }

    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            value = System.currentTimeMillis()
            delay(1000)
        }
    }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var burst by remember { mutableIntStateOf(0) }
    val celebrate = {
        if (cfg.confetti) burst += 1
        if (cfg.haptics) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }
    val today = dayKey(now)

    // Game: XP, levels and rewards are worked out from the saved data.
    val curDays = state.startMs?.let { ((now - it) / DAY_MS).toInt() } ?: 0
    val xpTotal = remember(state, curDays) { totalXp(state, now) }
    val xp = remember(xpTotal) { levelOf(xpTotal) }
    val quests = remember(state, today) { dailyQuests(state, now) }
    var lastXp by remember { mutableIntStateOf(xpTotal) }
    var rewardNote by remember { mutableStateOf("") }
    var bannerOn by remember { mutableStateOf(false) }
    var bannerTitle by remember { mutableStateOf("") }
    var bannerSub by remember { mutableStateOf("") }
    var levelUp by remember { mutableStateOf<XpInfo?>(null) }
    LaunchedEffect(xpTotal) {
        val delta = xpTotal - lastXp
        val before = levelOf(lastXp).level
        lastXp = xpTotal
        if (delta <= 0) {
            bannerOn = false
        } else {
            val note = rewardNote
            rewardNote = ""
            val perfect = note == "Task complete" && delta >= XP_TASK + XP_PERFECT_DAY
            bannerTitle = "+$delta XP"
            bannerSub = when {
                perfect -> "Perfect day bonus! Every task done"
                note.isNotEmpty() -> note
                else -> "New day completed"
            }
            bannerOn = true
            if (perfect || note.isEmpty()) celebrate()
            val after = levelOf(xpTotal)
            if (after.level > before) {
                levelUp = after
                if (cfg.sound) Sfx.playComplete(context)
            }
            delay(2400)
            bannerOn = false
        }
    }
    val doneToday = state.completions[today] ?: emptySet()
    val tasksDone = state.tasks.count { it.id in doneToday }

    val toggleTask: (Long) -> Unit = { id ->
        val wasDone = id in doneToday
        rewardNote = "Task complete"
        if (!wasDone) {
            if (cfg.sound) Sfx.playComplete(context)
            if (cfg.haptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            if (tasksDone + 1 == state.tasks.size) celebrate()
        }
        if (!wasDone) taskFinished(context, id)
        vm.toggleTask(id, today)
    }

    val tabs = listOf(
        "Home" to Icons.Outlined.Home,
        "Tasks" to Icons.Outlined.TaskAlt,
        "Journal" to Icons.Outlined.EditNote,
        "Progress" to Icons.Outlined.Insights,
        "Settings" to Icons.Outlined.Settings
    )

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = cs.background,
            bottomBar = {
                NavigationBar(containerColor = cs.surface) {
                    tabs.forEachIndexed { i, (label, icon) ->
                        val selected = tab == i
                        val s by animateFloatAsState(
                            if (selected) 1.18f else 1f,
                            spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium), label = "nav$i"
                        )
                        NavigationBarItem(
                            selected = selected,
                            onClick = { tab = i },
                            icon = {
                                Icon(
                                    icon, contentDescription = label,
                                    modifier = Modifier.graphicsLayer { scaleX = s; scaleY = s }
                                )
                            },
                            label = { Text(label) },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = cs.primary.copy(alpha = 0.18f),
                                selectedIconColor = cs.primary,
                                selectedTextColor = cs.primary,
                                unselectedIconColor = cs.onSurfaceVariant,
                                unselectedTextColor = cs.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        ) { padding ->
            val mod = Modifier.fillMaxSize().padding(padding)
            AnimatedContent(
                targetState = tab,
                transitionSpec = {
                    if (!cfg.animations) {
                        EnterTransition.None togetherWith ExitTransition.None
                    } else {
                        val dir = if (targetState > initialState) 1 else -1
                        (fadeIn(tween(280)) + slideInHorizontally(tween(320)) { full -> full / 8 * dir }) togetherWith
                            (fadeOut(tween(160)) + slideOutHorizontally(tween(320)) { full -> -full / 8 * dir })
                    }
                },
                label = "tabs"
            ) { page ->
            when (page) {
                0 -> HomeScreen(
                    state = state, now = now, tasksDone = tasksDone, tasksTotal = state.tasks.size,
                    xp = xp, quests = quests,
                    onTaskToggle = toggleTask,
                    onStart = vm::start,
                    onReset = vm::reset,
                    onQuickUrge = { rewardNote = "Win logged"; vm.urgeResisted() },
                    onLogUrge = { i, t, h -> rewardNote = "Win logged"; vm.urgeLogged(i, t, h) },
                    onGoal = vm::setGoal,
                    onChallenge = vm::setChallenge,
                    onCheckIn = { mood -> rewardNote = "Daily check-in"; vm.checkIn(mood, today) },
                    onPanicUsed = { if (!state.panicUsed) rewardNote = "SOS toolkit used"; vm.markPanicUsed() },
                    onCelebrate = celebrate,
                    modifier = mod
                )
                1 -> TasksScreen(
                    state = state, now = now,
                    onToggle = { id ->
                        rewardNote = "Task complete"
                        if (id !in doneToday) taskFinished(context, id)
                        vm.toggleTask(id, today)
                    },
                    onAdd = vm::addTask,
                    onUpdate = vm::updateTask,
                    onDelete = vm::deleteTask,
                    onCelebrate = celebrate,
                    onCompleted = {
                        if (cfg.sound) Sfx.playComplete(context)
                        if (cfg.haptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                    modifier = mod
                )
                2 -> JournalScreen(state, { m, n, t -> rewardNote = "Journal entry"; vm.addJournal(m, n, t) }, vm::deleteJournal, mod)
                3 -> ProgressScreen(state, now, mod)
                else -> SettingsScreen(
                    state = state, isDark = dark,
                    onWhy = vm::setWhy,
                    onTheme = vm::setTheme,
                    onAccent = vm::setAccent,
                    onGoal = vm::setGoal,
                    onSettings = vm::updateSettings,
                    onTestNotification = {
                        if (Notifier.canPost(context)) {
                            val (title, body) = buildMessage(KIND_TEST, state, System.currentTimeMillis())
                            Notifier.show(context, KIND_TEST, title, body)
                        } else {
                            Toast.makeText(context, "Allow notifications first, then tap again", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onSetPin = { pin -> vm.setPin(pin); unlocked = true },
                    onExport = {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Challenge Tracker backup")
                            putExtra(Intent.EXTRA_TEXT, vm.exportText())
                        }
                        context.startActivity(Intent.createChooser(send, "Export backup"))
                    },
                    onErase = vm::eraseAll,
                    modifier = mod
                )
            }
            }
        }
        Confetti(burst, Modifier.fillMaxSize())
        RewardBanner(
            visible = bannerOn, title = bannerTitle, subtitle = bannerSub,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 14.dp)
        )
        levelUp?.let { LevelUpDialog(it) { levelUp = null } }
    }
}

/** Ends today's alarm chain and clears waiting notifications once a task is finished in the app. */
private fun taskFinished(context: android.content.Context, id: Long) {
    try {
        AlarmController.markStarted(context, id, System.currentTimeMillis())
        AlarmController.stop(context, id)
        Notifier.cancel(context, 2000 + (id % 1000).toInt())
    } catch (e: Exception) { }
}
