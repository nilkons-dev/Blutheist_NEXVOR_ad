package com.ankan.nofaptracker.ui

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.Backspace
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.MilitaryTech
import androidx.compose.material.icons.outlined.SentimentDissatisfied
import androidx.compose.material.icons.outlined.SentimentNeutral
import androidx.compose.material.icons.outlined.SentimentSatisfied
import androidx.compose.material.icons.outlined.SentimentVeryDissatisfied
import androidx.compose.material.icons.outlined.SentimentVerySatisfied
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.Waves
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DirectionsRun
import androidx.compose.material.icons.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Icon with an explicit size and tint (used instead of text emoji everywhere). */
@Composable
fun AppIcon(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    tint: Color = LocalContentColor.current
) {
    Icon(icon, contentDescription = null, modifier = modifier.size(size), tint = tint)
}

fun moodIcon(value: Int): ImageVector = when (value) {
    1 -> Icons.Outlined.SentimentVeryDissatisfied
    2 -> Icons.Outlined.SentimentDissatisfied
    3 -> Icons.Outlined.SentimentNeutral
    4 -> Icons.Outlined.SentimentSatisfied
    else -> Icons.Outlined.SentimentVerySatisfied
}

fun badgeIcon(key: String): ImageVector = when (key) {
    "sprout" -> Icons.Outlined.Eco
    "fire" -> Icons.Outlined.LocalFireDepartment
    "medal" -> Icons.Outlined.MilitaryTech
    "shield" -> Icons.Outlined.Shield
    "premium" -> Icons.Outlined.WorkspacePremium
    "wave" -> Icons.Outlined.Waves
    "bolt" -> Icons.Outlined.Bolt
    "book" -> Icons.Outlined.MenuBook
    "done" -> Icons.Outlined.TaskAlt
    else -> Icons.Outlined.Air
}

val IconLightMode: ImageVector get() = Icons.Outlined.LightMode
val IconDarkMode: ImageVector get() = Icons.Outlined.DarkMode
val IconBreathe: ImageVector get() = Icons.Outlined.Air
val IconGround: ImageVector get() = Icons.Outlined.Visibility
val IconMove: ImageVector get() = Icons.Outlined.Bolt
val IconWhy: ImageVector get() = Icons.Outlined.FavoriteBorder
val IconStrong: ImageVector get() = Icons.Outlined.FitnessCenter
val IconLock: ImageVector get() = Icons.Outlined.Lock
val IconBackspace: ImageVector get() = Icons.Outlined.Backspace
val IconTrophy: ImageVector get() = Icons.Outlined.EmojiEvents

class TaskIcon(val label: String, val group: String, val icon: ImageVector)

/** 25 icons the player can attach to a task. The saved value is the index in this list. */
val TASK_ICONS: List<TaskIcon> = listOf(
    TaskIcon("Workout", "Body", Icons.Outlined.FitnessCenter),
    TaskIcon("Run", "Body", Icons.Outlined.DirectionsRun),
    TaskIcon("Water", "Body", Icons.Outlined.WaterDrop),
    TaskIcon("Meditate", "Body", Icons.Outlined.SelfImprovement),
    TaskIcon("Sleep", "Body", Icons.Outlined.Bedtime),
    TaskIcon("Meal", "Body", Icons.Outlined.Restaurant),
    TaskIcon("Read", "Mind", Icons.Outlined.MenuBook),
    TaskIcon("Think", "Mind", Icons.Outlined.Psychology),
    TaskIcon("Idea", "Mind", Icons.Outlined.Lightbulb),
    TaskIcon("Listen", "Mind", Icons.Outlined.Headphones),
    TaskIcon("Study", "Mind", Icons.Outlined.School),
    TaskIcon("Work", "Focus", Icons.Outlined.Work),
    TaskIcon("Code", "Focus", Icons.Outlined.Code),
    TaskIcon("Timer", "Focus", Icons.Outlined.Timer),
    TaskIcon("Create", "Focus", Icons.Outlined.Brush),
    TaskIcon("Call", "Life", Icons.Outlined.Call),
    TaskIcon("Clean", "Life", Icons.Outlined.CleaningServices),
    TaskIcon("Morning", "Life", Icons.Outlined.WbSunny),
    TaskIcon("Nature", "Life", Icons.Outlined.Eco),
    TaskIcon("Music", "Life", Icons.Outlined.MusicNote),
    TaskIcon("Language", "Life", Icons.Outlined.Language),
    TaskIcon("Save money", "Life", Icons.Outlined.Savings),
    TaskIcon("Self care", "Life", Icons.Outlined.FavoriteBorder),
    TaskIcon("Pets", "Life", Icons.Outlined.Pets),
    TaskIcon("Walk", "Body", Icons.Outlined.DirectionsWalk)
)

fun taskIcon(index: Int): ImageVector = TASK_ICONS.getOrElse(index) { TASK_ICONS[0] }.icon
