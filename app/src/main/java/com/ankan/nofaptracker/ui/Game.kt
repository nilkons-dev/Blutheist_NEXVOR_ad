package com.ankan.nofaptracker.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.ankan.nofaptracker.LEVEL_TITLES
import com.ankan.nofaptracker.Quest
import com.ankan.nofaptracker.XpInfo

/** Small banner that slides down from the top when XP is earned. */
@Composable
fun RewardBanner(visible: Boolean, title: String, subtitle: String, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = slideInVertically(spring(dampingRatio = 0.6f, stiffness = 300f)) { -it * 2 } + fadeIn(tween(200)),
        exit = slideOutVertically(tween(300)) { -it * 2 } + fadeOut(tween(250))
    ) {
        Row(
            Modifier.clip(RoundedCornerShape(50)).background(cs.primary)
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AppIcon(Icons.Filled.Star, size = 22.dp, tint = cs.onPrimary)
            Column {
                Text(title, color = cs.onPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                if (subtitle.isNotEmpty()) Text(subtitle, color = cs.onPrimary.copy(alpha = 0.85f), fontSize = 12.sp)
            }
        }
    }
}

/** Full screen celebration when the player reaches a new level. */
@Composable
fun LevelUpDialog(info: XpInfo, onDismiss: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val gold = LocalSage.current.gold
    val pop = remember { Animatable(0f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 120f)) }
    val glow by rememberInfiniteTransition(label = "lvl").animateFloat(
        0.55f, 1f, infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "glow"
    )
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.graphicsLayer { scaleX = 0.6f + 0.4f * pop.value; scaleY = 0.6f + 0.4f * pop.value; alpha = pop.value.coerceIn(0f, 1f) }
                .clip(RoundedCornerShape(26.dp)).background(cs.surface)
                .border(1.dp, gold.copy(alpha = 0.6f), RoundedCornerShape(26.dp))
                .padding(26.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(Modifier.size(120.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(120.dp)) {
                    drawCircle(gold.copy(alpha = 0.18f * glow), radius = size.minDimension / 2f)
                    drawCircle(gold.copy(alpha = 0.5f * glow), radius = size.minDimension / 2f - 6.dp.toPx(), style = Stroke(3.dp.toPx()))
                }
                AppIcon(Icons.Filled.Star, size = 56.dp, tint = gold)
            }
            Spacer(Modifier.height(10.dp))
            Text("LEVEL UP", color = gold, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, letterSpacing = 3.sp)
            Text("Level ${info.level}", fontSize = 44.sp, fontWeight = FontWeight.ExtraBold)
            Text(info.title, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = cs.primary)
            Spacer(Modifier.height(8.dp))
            Text(
                "Your discipline is paying off. Keep earning XP by finishing tasks and keeping your streak alive.",
                fontSize = 14.sp, color = cs.onSurfaceVariant, textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(18.dp))
            PButton("Continue", onDismiss, Modifier.fillMaxWidth())
        }
    }
}

/** Level badge with an XP ring, always visible on Home. */
@Composable
fun LevelCard(info: XpInfo, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val frac by animateFloatAsState(info.fraction, tween(900, easing = FastOutSlowInEasing), label = "xp")
    val next = LEVEL_TITLES[(info.level).coerceAtMost(LEVEL_TITLES.lastIndex)]
    AppCard(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(Modifier.size(72.dp), contentAlignment = Alignment.Center) {
                val track = cs.surfaceVariant
                val arc = cs.primary
                Canvas(Modifier.size(72.dp)) {
                    val sw = 7.dp.toPx()
                    val s = Size(size.width - sw, size.height - sw)
                    drawArc(track, 0f, 360f, false, Offset(sw / 2, sw / 2), s, style = Stroke(sw))
                    drawArc(arc, -90f, 360f * frac, false, Offset(sw / 2, sw / 2), s, style = Stroke(sw, cap = StrokeCap.Round))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("LV", fontSize = 10.sp, color = cs.onSurfaceVariant, fontWeight = FontWeight.Bold)
                    Text("${info.level}", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 24.sp)
                }
            }
            Column(Modifier.weight(1f)) {
                Text(info.title, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                Text("${info.into} / ${info.need} XP", fontSize = 13.sp, color = cs.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                AppProgressBar(frac)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Next: $next at level ${info.level + 1} · ${info.total} XP total",
                    fontSize = 11.5.sp, color = cs.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun QuestsCard(quests: List<Quest>, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val done = quests.count { it.done }
    AppCard(modifier) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Caps("Daily quests")
            Caps("$done / ${quests.size} done", color = cs.primary)
        }
        Spacer(Modifier.height(8.dp))
        quests.forEach { q ->
            val fill by animateFloatAsState(if (q.done) 1f else 0f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium), label = "quest")
            Row(
                Modifier.fillMaxWidth().padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    Modifier.graphicsLayer { scaleX = 0.85f + 0.15f * fill; scaleY = 0.85f + 0.15f * fill }
                        .size(24.dp).clip(CircleShape)
                        .background(if (q.done) cs.primary else Color.Transparent)
                        .border(2.dp, if (q.done) cs.primary else cs.surfaceVariant, CircleShape),
                    contentAlignment = Alignment.Center
                ) { if (q.done) AppIcon(Icons.Filled.Check, size = 15.dp, tint = cs.onPrimary) }
                Column(Modifier.weight(1f)) {
                    Text(q.title, fontWeight = FontWeight.SemiBold)
                    Text(q.progress, fontSize = 12.sp, color = cs.onSurfaceVariant)
                }
                Text(
                    "+${q.reward} XP", fontSize = 12.sp, fontWeight = FontWeight.Bold,
                    color = if (q.done) cs.primary else cs.onSurfaceVariant,
                    modifier = Modifier.clip(RoundedCornerShape(50))
                        .background((if (q.done) cs.primary else cs.onSurfaceVariant).copy(alpha = 0.12f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}
