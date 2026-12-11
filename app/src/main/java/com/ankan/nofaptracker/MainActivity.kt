package com.ankan.nofaptracker

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.Spring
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
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ankan.nofaptracker.ui.Confetti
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
        setContent { AppRoot() }
    }
}

@Composable
fun AppRoot(vm: TrackerViewModel = viewModel()) {
    val state by vm.state.collectAsState()
    NoFapTheme(state.themeMode, state.accent) { AppContent(vm, state) }
}

@Composable
private fun AppContent(vm: TrackerViewModel, state: TrackerState) {
    val cs = MaterialTheme.colorScheme
    val dark = isDarkMode(state.themeMode, isSystemInDarkTheme())
    val view = LocalView.current
    val context = LocalContext.current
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
            }
        }
    }

    var unlocked by rememberSaveable { mutableStateOf(false) }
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
    val today = dayKey(now)
    val doneToday = state.completions[today] ?: emptySet()
    val tasksDone = state.tasks.count { it.id in doneToday }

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
            when (tab) {
                0 -> HomeScreen(
                    state = state, now = now, tasksDone = tasksDone, tasksTotal = state.tasks.size,
                    isDark = dark,
                    onStart = vm::start,
                    onReset = vm::reset,
                    onQuickUrge = vm::urgeResisted,
                    onLogUrge = vm::urgeLogged,
                    onGoal = vm::setGoal,
                    onCheckIn = { mood -> vm.checkIn(mood, today) },
                    onPanicUsed = vm::markPanicUsed,
                    onToggleTheme = { vm.setTheme(if (dark) 0 else 1) },
                    onCelebrate = { burst += 1 },
                    modifier = mod
                )
                1 -> TasksScreen(
                    state = state, now = now,
                    onToggle = { id -> vm.toggleTask(id, today) },
                    onAdd = vm::addTask,
                    onDelete = vm::deleteTask,
                    onCelebrate = { burst += 1 },
                    modifier = mod
                )
                2 -> JournalScreen(state, vm::addJournal, vm::deleteJournal, mod)
                3 -> ProgressScreen(state, now, mod)
                else -> SettingsScreen(
                    state = state, isDark = dark,
                    onWhy = vm::setWhy,
                    onTheme = vm::setTheme,
                    onAccent = vm::setAccent,
                    onSetPin = { pin -> vm.setPin(pin); unlocked = true },
                    onExport = {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "NoFap Tracker backup")
                            putExtra(Intent.EXTRA_TEXT, vm.exportText())
                        }
                        context.startActivity(Intent.createChooser(send, "Export backup"))
                    },
                    onErase = vm::eraseAll,
                    modifier = mod
                )
            }
        }
        Confetti(burst, Modifier.fillMaxSize())
    }
}
