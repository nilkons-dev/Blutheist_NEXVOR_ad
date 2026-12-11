package com.ankan.nofaptracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ankan.nofaptracker.ui.HomeScreen
import com.ankan.nofaptracker.ui.JournalScreen
import com.ankan.nofaptracker.ui.NoFapTheme
import com.ankan.nofaptracker.ui.ProgressScreen
import com.ankan.nofaptracker.ui.SettingsScreen
import com.ankan.nofaptracker.ui.TasksScreen
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { NoFapTheme { AppRoot() } }
    }
}

@Composable
fun AppRoot(vm: TrackerViewModel = viewModel()) {
    val state by vm.state.collectAsState()
    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            value = System.currentTimeMillis()
            delay(1000)
        }
    }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val today = dayKey(now)
    val doneToday = state.completions[today] ?: emptySet()
    val tasksDone = state.tasks.count { it.id in doneToday }

    val tabs = listOf(
        "Home" to Icons.Filled.Home,
        "Tasks" to Icons.Filled.CheckCircle,
        "Journal" to Icons.Filled.Edit,
        "Progress" to Icons.Filled.DateRange,
        "Settings" to Icons.Filled.Settings
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                tabs.forEachIndexed { i, (label, icon) ->
                    NavigationBarItem(
                        selected = tab == i,
                        onClick = { tab = i },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label) },
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }
        }
    ) { padding ->
        val mod = Modifier.fillMaxSize().padding(padding)
        when (tab) {
            0 -> HomeScreen(
                state, now, tasksDone, state.tasks.size,
                vm::start, vm::reset, vm::urgeResisted, vm::setGoal, mod
            )
            1 -> TasksScreen(
                state, today,
                { id -> vm.toggleTask(id, today) }, vm::addTask, vm::deleteTask, mod
            )
            2 -> JournalScreen(state, vm::addJournal, vm::deleteJournal, mod)
            3 -> ProgressScreen(state, now, mod)
            else -> SettingsScreen(state, vm::setWhy, vm::eraseAll, mod)
        }
    }
}
