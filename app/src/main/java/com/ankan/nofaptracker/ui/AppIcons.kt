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
